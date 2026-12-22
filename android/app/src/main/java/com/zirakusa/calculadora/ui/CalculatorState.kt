package com.zirakusa.calculadora.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zirakusa.calculadora.data.CalcMemory
import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.data.HistoryStore
import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.Calculator
import com.zirakusa.calculadora.engine.NumberStyle

/** Every key. [text] is what it adds to the expression (functions open their parenthesis). */
enum class Key(val label: String, val text: String = label) {
    CLEAR("AC"), PERCENT("%"), BACK("⌫"), DIVIDE("÷"),
    SEVEN("7"), EIGHT("8"), NINE("9"), TIMES("×"),
    FOUR("4"), FIVE("5"), SIX("6"), MINUS("−"),
    ONE("1"), TWO("2"), THREE("3"), PLUS("+"),
    SCIENTIFIC("√π"), ZERO("0"), DOT(","), EQUALS("="),
    // The scientific keys, always all on view (4 rows of 4). INV turns sin cos tan ln log into their inverses.
    INV("inv"), ANGLE("rad"), LPAREN("("), RPAREN(")"),
    SIN("sin", "sin("), COS("cos", "cos("), TAN("tan", "tan("), PARENS("( )"),
    LN("ln", "ln("), LOG("log", "log("), SQRT("√", "√("), FACTORIAL("x!", "!"),
    PI("π"), E("e"), SQUARE("x²", "^2"), POWER("xʸ", "^"),
    /** In place of the switch key when both keypads are on view (sideways, tablets). */
    DOUBLE_ZERO("00");

    val isOperator get() = this in OPERATORS
    val isFunction get() = this in setOf(SIN, COS, TAN, LN, LOG, SQRT)

    companion object {
        val OPERATORS = setOf(DIVIDE, TIMES, MINUS, PLUS)
        val BASIC = entries.subList(0, 20).chunked(4)
        val SCIENCE = entries.subList(20, 36).chunked(4)
        /** The basic keys when the scientific ones are always on view: «00» instead of the switch. */
        val BASIC_WIDE = BASIC.map { row -> row.map { if (it == SCIENTIFIC) DOUBLE_ZERO else it } }
    }
}

/**
 * The one owner of a calculator: what is typed, where the cursor is, the live result, the error, degrees or radians and
 * the shared history. Every key goes in at the [cursor] (a tap on the expression moves it).
 */
class CalculatorState(private val store: HistoryStore, private val memory: CalcMemory = CalcMemory.InMemory(),
    private val now: () -> Long = System::currentTimeMillis) {
    var expression by mutableStateOf(memory.draft.take(Calculator.MAX_LENGTH)); private set
    /** Where the next key goes, 0..expression.length (the end unless the person tapped inside the expression). */
    var cursor by mutableIntStateOf(expression.length); private set
    var history by mutableStateOf(store.read()); private set
    /** Code of the last «=» that failed (shown until the next key). */
    var error by mutableStateOf<String?>(null); private set
    /** «TOO_LONG» when a key was refused because the expression is at its limit (shown until the next key). */
    var notice by mutableStateOf<String?>(null); private set
    var scientific by mutableStateOf(false); private set
    /** inv: sin cos tan ln log become sin⁻¹ cos⁻¹ tan⁻¹ eˣ 10ˣ until it is pressed again. */
    var inverse by mutableStateOf(false); private set
    var angle by mutableStateOf(memory.angle); private set
    /** True right after «=»: typing a digit starts over, typing an operator continues from the result. */
    private var justEvaluated = memory.draftDone && expression.isNotEmpty()

    /** Result while typing, internal form («15,5»); null when the expression is not complete yet or is a lone number. */
    val preview: String? get() = live()?.let(NumberStyle::internal)

    /** The live result in engine form («15.5»). */
    private fun live(): String? = if (LONE_NUMBER.matches(expression)) null
        else runCatching { Calculator.format(Calculator.evaluate(expression, angle)) }.getOrNull()

    /** What a key shows now: inv changes five of them; the angle key offers the other unit. */
    fun label(key: Key): String = when {
        key == Key.ANGLE -> angle.other.name.lowercase()
        inverse && key in INVERSES -> INVERSES.getValue(key).first
        else -> key.label
    }

    fun press(key: Key) {
        error = null; notice = null
        val wasResult = justEvaluated
        justEvaluated = false
        when {
            key == Key.CLEAR -> clearAll(wasResult)
            key == Key.BACK -> if (wasResult) clearAll(true) else edit { dropToken(it) }
            key == Key.EQUALS -> equals()
            key == Key.SCIENTIFIC -> scientific = !scientific
            key == Key.INV -> inverse = !inverse
            key == Key.ANGLE -> { angle = angle.other; memory.angle = angle }
            key == Key.PARENS -> insert { h -> if (shouldClose(h)) ")" else if (endsWithValue(h)) "×(" else "(" }
            key == Key.LPAREN -> insert { h -> if (endsWithValue(h)) "×(" else "(" }
            key == Key.RPAREN -> insert { h -> if (shouldClose(h)) ")" else "" }
            key == Key.DOT -> {
                if (wasResult) startOver()
                if (!numberAtCursor().contains(',')) insert { h ->
                    when {
                        h.isNotEmpty() && h.last().isDigit() -> ","
                        endsWithValue(h) -> "×0,"
                        else -> "0,"
                    }
                }
            }
            key in setOf(Key.PERCENT, Key.FACTORIAL, Key.POWER, Key.SQUARE) -> insert { h -> if (endsWithValue(h)) key.text else "" }
            key.isFunction || key == Key.PI || key == Key.E -> {
                // After «=» a function or a constant starts a new calculation.
                if (wasResult) startOver()
                val text = if (inverse && key in INVERSES) INVERSES.getValue(key).second else key.text
                insert { h -> if (endsWithValue(h)) "×$text" else text }
            }
            key.isOperator -> operator(key.label)
            key == Key.DOUBLE_ZERO -> digit("00", wasResult)
            else -> digit(key.label, wasResult)
        }
        saveDraft()
    }

    /** Long press on ⌫: everything goes, like AC. */
    fun clearAll() = press(Key.CLEAR)

    /** A tap inside the expression: the cursor goes there (never into the middle of «sin(»). */
    fun moveCursor(at: Int) {
        cursor = snap(expression, at.coerceIn(0, expression.length))
        justEvaluated = false
        saveDraft()
    }

    /** The arrow keys of a keyboard: one place left or right, a function name («sin(») at once. */
    fun step(direction: Int) {
        val head = expression.substring(0, cursor)
        val tail = expression.substring(cursor)
        val size = if (direction < 0) NAMES.firstOrNull { head.endsWith(it) }?.length ?: 1 else NAMES.firstOrNull { tail.startsWith(it) }?.length ?: 1
        cursor = (cursor + if (direction < 0) -size else size).coerceIn(0, expression.length)
        justEvaluated = false
        saveDraft()
    }

    /**
     * An AI typed [text] through calc_type: it appears on the screen in the calculator's own symbols, and with [equals]
     * «=» is pressed (saved in the history like a user's). Returns the result (engine form), or null.
     */
    fun typeFromAi(text: String, equals: Boolean): String? {
        val typed = text.replace('*', '×').replace('/', '÷').replace('-', '−').replace('.', ',').filterNot { it.isWhitespace() }
        if (typed.length > Calculator.MAX_LENGTH) throw CalcError("TOO_LONG", "The expression is longer than ${Calculator.MAX_LENGTH} characters.")
        // An unfinished calculation goes to the history first, as with reuse() (not when the AI retypes the same one).
        // One that has no result yet («7×», «(2+3») cannot be kept there, so it is never replaced: DRAFT_ON_SCREEN.
        if (!justEvaluated && typed != expression) {
            if (live() == null && expression.isNotEmpty() && !LONE_NUMBER.matches(expression))
                throw CalcError("DRAFT_ON_SCREEN", "The person has an unfinished calculation on the screen; ask them to finish or clear it first.")
            keepUnsaved()
        }
        expression = typed
        cursor = expression.length
        error = null; justEvaluated = false
        if (equals) equals()
        saveDraft()
        return if (equals && error == null) history.firstOrNull()?.result else null
    }

    /** Reuses a past calculation's expression (tap on it in the history). */
    fun reuse(entry: Entry) {
        if (!justEvaluated) keepUnsaved()
        expression = entry.expression.take(Calculator.MAX_LENGTH); cursor = expression.length
        error = null; justEvaluated = false
        saveDraft()
    }

    /** Inserts a past result at the cursor (tap on the result in the history); after «=» it replaces the old result. */
    fun insertResult(entry: Entry) {
        if (justEvaluated) startOver()
        error = null; justEvaluated = false
        val value = NumberStyle.internal(entry.result)
        insert { h ->
            val text = if (value.startsWith("−") && h.isNotEmpty()) "($value)" else value
            if (endsWithValue(h)) "×$text" else text
        }
        saveDraft()
    }

    /** What «Copiar» takes (internal form): the result on screen, or the expression when there is none. */
    fun copyText(): String = preview ?: expression

    /** Pasted text, cleaned for [style] (the language's separators) and inserted at the cursor. */
    fun paste(text: String, style: NumberStyle) {
        val clean = style.clean(text)
        if (clean.isEmpty()) return
        if (justEvaluated) startOver()
        error = null; notice = null; justEvaluated = false
        insert { clean }
        saveDraft()
    }

    /**
     * A calculation with a live result that is about to be lost without «=» (AC, leaving the app, closing the floating
     * window, reusing another one) goes to the history anyway, marked [Entry.auto]. Nothing is saved twice in a row.
     */
    fun keepUnsaved() {
        if (justEvaluated) return
        val result = live() ?: return
        if (history.firstOrNull()?.expression == expression) return
        history = (listOf(Entry(expression, result, now(), auto = true, angle = angleTag())) + history).take(HistoryStore.MAX)
        store.write(history)
    }
    fun clearHistory() { history = emptyList(); store.write(history) }
    /** History written elsewhere (the floating window shares it). */
    fun reloadHistory() { history = store.read() }

    private fun startOver() { expression = ""; cursor = 0 }
    private fun clearAll(wasResult: Boolean) { if (!wasResult) keepUnsaved(); startOver() }

    private fun angleTag() = if (Calculator.usesAngle(expression)) angle.name else null

    private fun equals() {
        if (expression.isEmpty()) return
        try {
            val result = Calculator.format(Calculator.evaluate(expression, angle))
            history = (listOf(Entry(expression, result, now(), angle = angleTag())) + history).take(HistoryStore.MAX)
            store.write(history)
            expression = NumberStyle.internal(result)
            cursor = expression.length
            justEvaluated = true
        } catch (failure: CalcError) { error = failure.code }
    }

    private fun digit(d: String, wasResult: Boolean) {
        if (wasResult) startOver()
        val number = numberBeforeCursor()
        val after = expression.substring(cursor).firstOrNull()
        val numberGoesOn = after != null && (after.isDigit() || after == ',')
        when {
            d == "00" && number == "0" -> Unit
            d == "00" && number.isEmpty() -> insert { h -> if (h.isNotEmpty() && h.last() in ")%!πe") "×0" else "0" }
            number == "0" && !numberGoesOn -> edit { it.dropLast(1) + d }
            else -> insert { h -> if (h.isNotEmpty() && h.last() in ")%!πe") "×$d" else d }
        }
    }

    private fun operator(op: String) {
        val head = expression.substring(0, cursor)
        val last = head.lastOrNull()
        when {
            last == null -> if (op == "−") insert { op }
            last.toString() in OPERATOR_TEXT -> if (head.length > 1) edit { it.dropLast(1) + op }
            last == '(' || last == '^' -> if (op == "−") insert { op }
            else -> insert { op }
        }
    }

    /** Replaces what is before the cursor with [change] of it; what is after the cursor stays. */
    private fun edit(change: (String) -> String) {
        val head = change(expression.substring(0, cursor))
        val tail = expression.substring(cursor)
        if (head.length + tail.length > Calculator.MAX_LENGTH) { notice = "TOO_LONG"; return }
        expression = head + tail
        cursor = head.length
    }

    /** Inserts at the cursor what [text] decides from what is before it (empty: nothing). */
    private fun insert(text: (String) -> String) {
        val add = text(expression.substring(0, cursor))
        if (add.isNotEmpty()) edit { it + add }
    }

    private fun saveDraft() { memory.draft = expression; memory.draftDone = justEvaluated }

    private fun numberBeforeCursor() = expression.substring(0, cursor).takeLastWhile { it.isDigit() || it == ',' }
    /** The whole number the cursor is in (before and after it), to keep one comma per number. */
    private fun numberAtCursor() = numberBeforeCursor() + expression.substring(cursor).takeWhile { it.isDigit() || it == ',' }

    companion object {
        private val OPERATOR_TEXT = setOf("+", "−", "×", "÷")
        private val LONE_NUMBER = Regex("^−?[\\d,]+(E[+−]?\\d+)?$")
        /** The keys inv changes: what they show and what they type. */
        private val INVERSES = mapOf(Key.SIN to ("sin⁻¹" to "sin⁻¹("), Key.COS to ("cos⁻¹" to "cos⁻¹("), Key.TAN to ("tan⁻¹" to "tan⁻¹("),
            Key.LN to ("eˣ" to "e^("), Key.LOG to ("10ˣ" to "10^("))
        private val NAMES = listOf("sin⁻¹(", "cos⁻¹(", "tan⁻¹(", "sin(", "cos(", "tan(", "ln(", "log(", "√(")

        /** ⌫ removes a whole function name («sin(», «sin⁻¹(») at once. */
        fun dropToken(text: String) = NAMES.firstOrNull { text.endsWith(it) }?.let { text.dropLast(it.length) } ?: text.dropLast(1)

        /** [at] moved to the end of a function name it falls inside, so the cursor never splits «sin(». */
        fun snap(text: String, at: Int): Int {
            var i = 0
            while (i < text.length) {
                val name = NAMES.firstOrNull { text.startsWith(it, i) }
                if (name != null) { if (at > i && at < i + name.length) return i + name.length; i += name.length } else i++
            }
            return at
        }

        private fun endsWithValue(h: String) = h.isNotEmpty() && (h.last().isDigit() || h.last() in ")%,!πe")
        private fun shouldClose(h: String) = h.count { it == '(' } > h.count { it == ')' } && endsWithValue(h)
    }
}
