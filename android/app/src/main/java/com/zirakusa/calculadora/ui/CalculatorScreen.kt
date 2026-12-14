package com.zirakusa.calculadora.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R

/**
 * Top: the tape (the last calculation, tap to bring it back) on the left; history and the floating window (PiP) on the
 * right. Then the display and the keypad (with the scientific rows when on; always scientific when the phone is sideways).
 * The modes (divisas, unidades, oficios) and Ajustes live on the rail above (`ModesScreen`).
 */
@Composable fun CalculatorScreen(state: CalculatorState, onFloat: () -> Unit) {
    var showHistory by remember { mutableStateOf(false) }
    val spoken = Key.entries.associateWith { describe(it) }
    val window = LocalWindowInfo.current.containerSize
    val wide = window.width > window.height
    Column(Modifier.fillMaxSize().background(CalcColors.Background).systemBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { if (!showHistory) Tape(state) }
            PillButtons(Triple(Icons.Outlined.History, R.string.history, showHistory to { showHistory = !showHistory; state.reloadHistory() }),
                Triple(Icons.Outlined.PictureInPictureAlt, R.string.floating, false to onFloat))
        }
        Display(state, Modifier.fillMaxWidth().weight(if (showHistory) .5f else 1f))
        if (showHistory) HistoryPanel(state, spoken::getValue, Modifier.weight(1.4f)) { showHistory = false }
        else {
            // Sideways the screen is wide and short: always scientific, every key in 4 rows that fit.
            if (wide) Keypad(Key.LANDSCAPE, state::press, spoken::getValue, Modifier.fillMaxWidth().fillMaxHeight(.66f),
                gap = 8, small = true, round = false)
            else if (state.scientific) Keypad(Key.EXTRA + Key.BASIC, state::press, spoken::getValue, Modifier.fillMaxWidth().fillMaxHeight(.8f),
                gap = 8, small = true, round = false)
            else Keypad(Key.BASIC, state::press, spoken::getValue, Modifier.fillMaxWidth())
        }
    }
}

/** The paper tape: the last saved calculation, small and quiet; a tap writes it again on the display. */
@Composable private fun Tape(state: CalculatorState) {
    val last = state.history.firstOrNull() ?: return
    Row(Modifier.clip(CircleShape).clickable { state.reuse(last) }.padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.AutoMirrored.Outlined.ReceiptLong, null, Modifier.size(18.dp), tint = CalcColors.Accent)
        Text("${last.expression} = ${CalculatorState.shown(last.result)}", Modifier.padding(start = 8.dp), color = CalcColors.Muted,
            fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TABULAR)
    }
}

/** Figures that line up (each digit as wide as the others), as on a till roll. */
internal val TABULAR = TextStyle(fontFeatureSettings = "tnum")

/** What is typed (big, right-aligned) and, below, the live result on an accent tab, or the error. */
@Composable fun Display(state: CalculatorState, modifier: Modifier, big: Int = 52) {
    Column(modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.End) {
        Text(state.expression, Modifier.fillMaxWidth(), textAlign = TextAlign.End, fontSize = big.sp, lineHeight = (big + 6).sp,
            maxLines = 3, overflow = TextOverflow.StartEllipsis, color = CalcColors.Text, style = TABULAR)
        val error = state.error?.let { errorText(it) }
        val preview = state.preview
        Box(Modifier.padding(top = 6.dp).heightIn(min = 34.dp), contentAlignment = Alignment.CenterEnd) {
            when {
                error != null -> Text(error, color = CalcColors.Error, fontSize = (big / 2).sp, maxLines = 1)
                preview != null -> Text("= $preview", Modifier.clip(RoundedCornerShape(10.dp)).background(CalcColors.Accent.copy(alpha = .14f))
                    .padding(horizontal = 10.dp, vertical = 2.dp), color = CalcColors.Accent, fontSize = (big / 2).sp, maxLines = 1, style = TABULAR)
            }
        }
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
