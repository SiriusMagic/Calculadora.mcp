package com.zirakusa.calculadora.ui

import android.view.SoundEffectConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.familia.ui.FamiliaEmptyState

/**
 * Past calculations in place of the keypad. A tap on the expression writes it again; a tap on the result puts that number
 * at the cursor. Entries with sin, cos or tan say DEG or RAD. «Borrar todo» asks first (red button), then pulses and
 * clicks. With [withKeys], the operators stand on the right so a result can be used at once.
 */
@Composable fun HistoryPanel(state: CalculatorState, describe: (Key) -> String, modifier: Modifier, withKeys: Boolean = true, onClose: () -> Unit) {
    var asking by remember { mutableStateOf(false) }
    val style = numberStyle()
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val useResult = stringResource(R.string.history_use_result)
    Row(modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f).fillMaxHeight()) {
            if (state.history.isEmpty()) FamiliaEmptyState(Icons.Outlined.History, stringResource(R.string.history_empty_title),
                stringResource(R.string.history_empty), Modifier.weight(1f))
            else LazyColumn(Modifier.weight(1f)) {
                items(state.history) { entry ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.End) {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { state.reuse(entry); onClose() }
                            .padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            entry.angle?.let {
                                Text(it, Modifier.clip(CircleShape).background(CalcColors.Chip).padding(horizontal = 8.dp, vertical = 2.dp),
                                    color = CalcColors.Accent, fontSize = 11.sp)
                            }
                            Text(style.render(entry.expression).text, Modifier.weight(1f).padding(start = 6.dp), color = CalcColors.Muted, fontSize = 17.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End, style = TABULAR)
                        }
                        Text(style.result(entry.result), Modifier.clip(RoundedCornerShape(12.dp))
                            .clickable { state.insertResult(entry); onClose() }.semantics { contentDescription = useResult }
                            .padding(horizontal = 6.dp, vertical = 2.dp), color = CalcColors.Text, fontSize = 26.sp, style = TABULAR)
                        if (entry.auto) Text(stringResource(R.string.history_auto), Modifier.padding(horizontal = 6.dp), color = CalcColors.Muted, fontSize = 12.sp)
                    }
                    HorizontalDivider(color = CalcColors.Chip)
                }
            }
            Row(Modifier.padding(top = 12.dp)) {
                Round(Icons.AutoMirrored.Outlined.ArrowBack, R.string.back, onClick = onClose)
                Spacer(Modifier.weight(1f))
                if (state.history.isNotEmpty()) Round(Icons.Outlined.Delete, R.string.history_clear, tint = CalcColors.Error) { asking = true }
            }
        }
        if (withKeys) Keypad(listOf(Key.BACK, Key.DIVIDE, Key.TIMES, Key.MINUS, Key.PLUS, Key.EQUALS).map { listOf(it) }, state::press, describe,
            Modifier.padding(start = 16.dp).width(84.dp), gap = 10, onLongKey = { state.clearAll() })
    }
    if (asking) AlertDialog({ asking = false }, title = { Text(stringResource(R.string.settings_history_clear_title)) },
        text = { Text(stringResource(R.string.settings_history_clear_text)) },
        confirmButton = {
            TextButton({
                asking = false
                state.clearHistory()
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                view.playSoundEffect(SoundEffectConstants.CLICK)
            }) { Text(stringResource(R.string.history_clear), color = CalcColors.Error) }
        },
        dismissButton = { TextButton({ asking = false }) { Text(stringResource(R.string.cancel)) } })
}
