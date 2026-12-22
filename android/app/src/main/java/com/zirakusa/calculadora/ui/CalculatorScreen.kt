package com.zirakusa.calculadora.ui

import android.content.ClipData
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.engine.NumberStyle
import kotlinx.coroutines.launch

/** Where the calculator's top bar leads (each opens its own screen; Atrás comes back here). */
enum class Place { CURRENCY, UNITS, TRADES, SETTINGS }

/**
 * Top: the floating window on the left; history, currencies, units, trades and Ajustes on the right (our own icons).
 * Below: the tape (the last calculation), the display (expression with a cursor, then the live result) and the keypad.
 * Sideways, and on tablets, the scientific and basic keypads are both on view and «00» takes the switch key's place;
 * sideways the history sits on the left. [onOpen] goes to another screen.
 */
@Composable fun CalculatorScreen(state: CalculatorState, onFloat: () -> Unit, onOpen: (Place) -> Unit = {}) {
    var showHistory by rememberSaveable { mutableStateOf(false) }
    BackHandler(showHistory) { showHistory = false }
    val spoken = describeAll()
    val labels = keyLabels(state)
    val window = LocalWindowInfo.current.containerSize
    val sideways = window.width > window.height
    val both = sideways || LocalConfiguration.current.smallestScreenWidthDp >= 600
    // A hardware keyboard types here (Keyboard): the screen takes the focus so it hears the keys first.
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(Modifier.fillMaxSize().focusRequester(focus).focusable().onPreviewKeyEvent { Keyboard.handle(it.nativeKeyEvent, state) }
        .background(CalcColors.Background).systemBarsPadding()
        .padding(horizontal = 16.dp, vertical = if (sideways) 6.dp else 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BarButton(Glyphs.Floating, R.string.floating, round = true, onClick = onFloat)
            Box(Modifier.weight(1f).padding(horizontal = 6.dp)) { if (!showHistory && sideways) Tape(state) }
            Row(Modifier.clip(CircleShape).background(CalcColors.Chip).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                BarButton(Glyphs.History, R.string.history, lit = showHistory) { showHistory = !showHistory; state.reloadHistory() }
                BarButton(Glyphs.Currency, R.string.mode_currency) { onOpen(Place.CURRENCY) }
                BarButton(Glyphs.Ruler, R.string.mode_units) { onOpen(Place.UNITS) }
                BarButton(Glyphs.HardHat, R.string.mode_trades) { onOpen(Place.TRADES) }
                BarButton(Glyphs.Gear, R.string.settings) { onOpen(Place.SETTINGS) }
            }
        }
        if (!sideways && !showHistory) Box(Modifier.padding(top = 6.dp)) { Tape(state) }
        val keys: @Composable (Modifier) -> Unit = { m ->
            val longBack: (Key) -> Unit = { state.clearAll() }
            val lit: (Key) -> Boolean = { it == Key.INV && state.inverse }
            @Composable fun pad(rows: List<List<Key>>, modifier: Modifier, gap: Int) = Keypad(rows, state::press, spoken::getValue, modifier,
                gap = gap, small = true, round = false, labelOf = labels, onLongKey = longBack, lit = lit)
            when {
                both && sideways -> Row(m, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pad(Key.SCIENCE, Modifier.weight(1f).fillMaxHeight(), 6)
                    pad(Key.BASIC_WIDE, Modifier.weight(1f).fillMaxHeight(), 6)
                }
                both -> Column(m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pad(Key.SCIENCE, Modifier.fillMaxWidth().weight(4f), 8)
                    pad(Key.BASIC_WIDE, Modifier.fillMaxWidth().weight(5f), 8)
                }
                state.scientific -> pad(Key.SCIENCE + Key.BASIC, m, 8)
                else -> Keypad(Key.BASIC, state::press, spoken::getValue, Modifier.fillMaxWidth(), labelOf = labels, onLongKey = longBack)
            }
        }
        if (sideways) {
            Row(Modifier.fillMaxSize()) {
                if (showHistory) HistoryPanel(state, spoken::getValue, Modifier.fillMaxWidth(.38f).padding(end = 12.dp), withKeys = false) { showHistory = false }
                Column(Modifier.weight(1f)) {
                    Display(state, Modifier.fillMaxWidth().weight(1f), big = 40, showAngle = true)
                    keys(Modifier.fillMaxWidth().fillMaxHeight(.72f))
                }
            }
        } else {
            Display(state, Modifier.fillMaxWidth().weight(if (showHistory) .5f else 1f), showAngle = both || state.scientific)
            if (showHistory) HistoryPanel(state, spoken::getValue, Modifier.weight(1.4f)) { showHistory = false }
            else keys(Modifier.fillMaxWidth().fillMaxHeight(if (both) .7f else .8f))
        }
    }
}

/** One icon of the top bar, in the accent while [lit] (the open history); [round]: a lone round button. */
@Composable private fun BarButton(icon: ImageVector, label: Int, lit: Boolean = false, round: Boolean = false, onClick: () -> Unit) {
    val modifier = if (round) Modifier.size(52.dp).clip(CircleShape).background(CalcColors.Chip) else Modifier.size(48.dp)
    IconButton(onClick, modifier) { Icon(icon, stringResource(label), tint = if (lit) CalcColors.Accent else CalcColors.Text) }
}

/** The paper tape: the last saved calculation, small and quiet; a tap writes it again on the display. */
@Composable private fun Tape(state: CalculatorState) {
    val last = state.history.firstOrNull() ?: return
    val style = numberStyle()
    Row(Modifier.clip(CircleShape).clickable { state.reuse(last) }.padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.AutoMirrored.Outlined.ReceiptLong, null, Modifier.size(18.dp), tint = CalcColors.Accent)
        Text("${style.render(last.expression).text} = ${style.result(last.result)}", Modifier.padding(start = 8.dp), color = CalcColors.Muted,
            fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TABULAR)
    }
}

/** Figures that line up (each digit as wide as the others), as on a till roll. */
internal val TABULAR = TextStyle(fontFeatureSettings = "tnum")

/** The language's separators («1.234,5» or «1,234.5»), from the phone's or the app's language. */
@Composable fun numberStyle(): NumberStyle {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { NumberStyle.of(locale) }
}

/**
 * What is typed (big, right-aligned, thousands grouped for the language; smaller as it grows) with a cursor: a tap puts
 * the cursor there, a long press offers «Copiar» and «Pegar». Below, the live result on an accent tab (a long press
 * copies it), the error or the length warning; TalkBack reads it when it changes. [editable] false: no cursor or menu.
 * [showAngle]: the scientific keys are on view, so «DEG» or «RAD» says which unit sin, cos and tan use now.
 */
@Composable fun Display(state: CalculatorState, modifier: Modifier, big: Int = 52, editable: Boolean = true, showAngle: Boolean = false) {
    val style = numberStyle()
    val rendered = remember(state.expression, style) { style.render(state.expression) }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    BackHandler(menu) { menu = false }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val length = rendered.text.length
    val size = when { length <= 10 -> big; length <= 16 -> big * 4 / 5; length <= 28 -> big * 3 / 5; else -> big / 2 }
    val scroll = rememberScrollState()
    LaunchedEffect(state.expression) { scroll.scrollTo(scroll.maxValue) }
    val accent = CalcColors.Accent
    val clipLabel = stringResource(R.string.app_name)
    fun copy(text: String) = scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(clipLabel, style.plain(text)))) }
    Column(modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.End) {
        if (showAngle) Text(state.angle.name, Modifier.align(Alignment.Start).padding(bottom = 4.dp).clip(CircleShape).background(CalcColors.Chip)
            .padding(horizontal = 10.dp, vertical = 3.dp), color = CalcColors.Accent, fontSize = 13.sp)
        if (menu) Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuChip(R.string.copy) { menu = false; copy(state.copyText()) }
            MenuChip(R.string.paste) {
                menu = false
                scope.launch {
                    clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.let { state.paste(it.toString(), style) }
                }
            }
        }
        Box(Modifier.weight(1f, fill = false).verticalScroll(scroll)) {
            Text(rendered.text, Modifier.fillMaxWidth()
                .then(if (!editable) Modifier else Modifier.pointerInput(rendered) {
                    detectTapGestures(onTap = { p -> menu = false; layout?.let { state.moveCursor(rendered.toInternal(it.getOffsetForPosition(p))) } },
                        onLongPress = { menu = true })
                })
                .drawWithContent {
                    drawContent()
                    val l = layout
                    if (editable && l != null && state.cursor < state.expression.length) {
                        val r = l.getCursorRect(rendered.toShown(state.cursor).coerceAtMost(l.layoutInput.text.length))
                        drawRect(accent, Offset(r.left - 1.5f, r.top + r.height * .1f), Size(3.dp.toPx(), r.height * .8f))
                    }
                },
                textAlign = TextAlign.End, fontSize = size.sp, lineHeight = (size + 6).sp, color = CalcColors.Text, style = TABULAR,
                onTextLayout = { layout = it })
        }
        val error = (state.error ?: state.notice)?.let { errorText(it) }
        val preview = state.preview
        Box(Modifier.padding(top = 6.dp).heightIn(min = 34.dp).semantics { liveRegion = LiveRegionMode.Polite }, contentAlignment = Alignment.CenterEnd) {
            when {
                error != null -> Text(error, color = CalcColors.Error, fontSize = (big / 2).sp, maxLines = 2, textAlign = TextAlign.End)
                preview != null -> Text("= ${style.render(preview).text}", Modifier.clip(RoundedCornerShape(10.dp))
                    .combinedClickable(onLongClick = { copy(preview) }, onClick = {})
                    .background(CalcColors.Accent.copy(alpha = .14f))
                    .padding(horizontal = 10.dp, vertical = 2.dp), color = CalcColors.Accent, fontSize = (big / 2).sp, maxLines = 1,
                    overflow = TextOverflow.StartEllipsis, style = TABULAR)
            }
        }
    }
}

@Composable private fun MenuChip(label: Int, onClick: () -> Unit) =
    Text(stringResource(label), Modifier.clip(CircleShape).background(CalcColors.Chip).clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 8.dp), color = CalcColors.Text, fontSize = 15.sp)

@Composable fun errorText(code: String) = stringResource(when (code) {
    "DIVISION_BY_ZERO" -> R.string.error_zero
    "UNDEFINED" -> R.string.error_undefined
    "PARENTHESES" -> R.string.error_parentheses
    "INCOMPLETE" -> R.string.error_incomplete
    "DOMAIN" -> R.string.error_domain
    "TOO_BIG" -> R.string.error_too_big
    "TOO_LONG", "TOO_DEEP" -> R.string.error_too_long
    else -> R.string.error_syntax
})

/** What each key shows now (inv, the angle key, the language's decimal separator). */
@Composable fun keyLabels(state: CalculatorState): (Key) -> String {
    val decimal = numberStyle().decimal.toString()
    return { key -> if (key == Key.DOT) decimal else state.label(key) }
}

@Composable fun describeAll(): Map<Key, String> = Key.entries.associateWith { describe(it) }

@Composable fun describe(key: Key) = when (key) {
    Key.CLEAR -> stringResource(R.string.key_clear)
    Key.BACK -> stringResource(R.string.key_back)
    Key.PARENS -> stringResource(R.string.key_parens)
    Key.LPAREN -> stringResource(R.string.key_open_paren)
    Key.RPAREN -> stringResource(R.string.key_close_paren)
    Key.EQUALS -> stringResource(R.string.key_equals)
    Key.SCIENTIFIC -> stringResource(R.string.key_scientific)
    Key.INV -> stringResource(R.string.key_inv)
    Key.ANGLE -> stringResource(R.string.key_angle)
    Key.DOT -> numberStyle().decimal.toString()
    else -> key.label
}
