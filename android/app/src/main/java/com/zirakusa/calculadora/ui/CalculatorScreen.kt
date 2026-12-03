package com.zirakusa.calculadora.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R

/**
 * Top: ☰ (the side menu) on the left; history and the floating window (PiP) on the right. Then the display and the keypad
 * (with the scientific rows when on; always scientific when the phone is sideways). [quick]: shortcuts shown by a long press on Σ.
 */
@Composable fun CalculatorScreen(state: CalculatorState, onFloat: () -> Unit, onMenu: () -> Unit,
    quick: List<Pair<String, () -> Unit>> = emptyList()) {
    var showHistory by remember { mutableStateOf(false) }
    val spoken = Key.entries.associateWith { describe(it) }
    val window = LocalWindowInfo.current.containerSize
    val wide = window.width > window.height
    Column(Modifier.fillMaxSize().background(CalcColors.Background).systemBarsPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Round(Icons.Outlined.Menu, R.string.menu, onClick = onMenu)
            Spacer(Modifier.weight(1f))
            PillButtons(Triple(Icons.Outlined.History, R.string.history, showHistory to { showHistory = !showHistory; state.reloadHistory() }),
                Triple(Icons.Outlined.PictureInPictureAlt, R.string.floating, false to onFloat))
        }
        Display(state, Modifier.fillMaxWidth().weight(if (showHistory) .5f else 1f))
        if (showHistory) HistoryPanel(state, spoken::getValue, Modifier.weight(1.4f)) { showHistory = false }
        else {
            // Sideways the screen is wide and short: always scientific, every key in 4 rows that fit.
            if (wide) Keypad(Key.LANDSCAPE, state::press, spoken::getValue, Modifier.fillMaxWidth().fillMaxHeight(.66f),
                gap = 8, small = true, round = false, quick = quick)
            else if (state.scientific) Keypad(Key.EXTRA + Key.BASIC, state::press, spoken::getValue, Modifier.fillMaxWidth().fillMaxHeight(.8f),
                gap = 8, small = true, round = false, quick = quick)
            else Keypad(Key.BASIC, state::press, spoken::getValue, Modifier.fillMaxWidth(), quick = quick)
        }
    }
}

/** What is typed (big, right-aligned) and the live result or the error. */
@Composable fun Display(state: CalculatorState, modifier: Modifier, big: Int = 52) {
    Column(modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.End) {
        Text(state.expression, Modifier.fillMaxWidth(), textAlign = TextAlign.End, fontSize = big.sp, lineHeight = (big + 6).sp,
            maxLines = 3, overflow = TextOverflow.StartEllipsis, color = CalcColors.Text)
        val error = state.error?.let { errorText(it) }
        Text(error ?: state.preview?.let { "= $it" } ?: "", Modifier.padding(top = 4.dp).heightIn(min = 30.dp), fontSize = (big / 2).sp,
            color = if (error != null) CalcColors.Error else CalcColors.Muted, maxLines = 1)
    }
}

@Composable fun errorText(code: String) = stringResource(when (code) {
    "DIVISION_BY_ZERO" -> R.string.error_zero
    "PARENTHESES" -> R.string.error_parentheses
    "INCOMPLETE" -> R.string.error_incomplete
    "DOMAIN" -> R.string.error_domain
    "TOO_BIG" -> R.string.error_too_big
    else -> R.string.error_syntax
})

@Composable fun describe(key: Key) = when (key) {
    Key.CLEAR -> stringResource(R.string.key_clear)
    Key.BACK -> stringResource(R.string.key_back)
    Key.PARENS -> stringResource(R.string.key_parens)
    Key.EQUALS -> stringResource(R.string.key_equals)
    Key.SCIENTIFIC -> stringResource(R.string.key_scientific)
    else -> key.label
}
