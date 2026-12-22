package com.zirakusa.calculadora.ui.convert

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.ui.CalcColors
import com.zirakusa.calculadora.ui.Round
import com.zirakusa.calculadora.ui.TABULAR
import com.zirakusa.calculadora.ui.numberStyle
import com.zirakusa.familia.ui.FamiliaSkeleton
import kotlinx.coroutines.launch

/** One choice in a row's list: its code, what it is called, and a badge (a flag, a symbol). */
data class Choice(val code: String, val name: String, val badge: String)

/**
 * The currency converter's screen: rows, a footer line, quick actions as chips (with «Pegar») and the converter keypad.
 * Tapping a row's code opens a sheet from below to pick another ([PickerSheet]); a long press on a row copies its
 * amount. [onBack] null: no header. While [loading] (the first download of the rates) the other rows show the silhouette
 * of their amount. [recent]: codes used last, on top of the sheet; [onPicked] hears every pick.
 */
@Composable fun ConverterScreen(title: String, state: ConverterState, choices: List<Choice>, footer: String,
    actions: List<Pair<String, () -> Unit>>, onBack: (() -> Unit)?, loading: Boolean = false, recent: List<String> = emptyList(),
    onPicked: (String) -> Unit = {}, top: @Composable () -> Unit = {}) {
    var picking by remember { mutableStateOf<Int?>(null) }
    state.style = numberStyle()
    Column(Modifier.fillMaxSize().background(CalcColors.Background).systemBarsPadding().padding(16.dp)) {
        if (onBack != null) ConverterHeader(title, onBack)
        top()
        ConverterRows(state, choices, loading) { picking = it }
        Spacer(Modifier.weight(1f))
        ConverterFooter(state, footer, actions)
        ConverterKeypad(state, Modifier.fillMaxWidth().fillMaxHeight(.58f))
    }
    picking?.let { row ->
        PickerSheet(choices, state.codes[row], recent, { state.pick(row, it); onPicked(it); picking = null }) { picking = null }
    }
}

@Composable fun ConverterHeader(title: String, onBack: () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    Round(Icons.AutoMirrored.Outlined.ArrowBack, R.string.back, onClick = onBack)
    Text(title, Modifier.weight(1f).padding(horizontal = 16.dp), fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** The rows: tap one to type in it, tap its code to choose another, hold it to copy its amount. */
@Composable fun ConverterRows(state: ConverterState, choices: List<Choice>, loading: Boolean = false, onPick: (Int) -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val label = stringResource(R.string.app_name)
    state.codes.indices.forEach { row ->
        val choice = choices.firstOrNull { it.code == state.codes[row] }
        val active = row == state.active
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(20.dp))
            .background(if (active) CalcColors.Chip else Color.Transparent)
            .combinedClickable(onLongClick = {
                state.value(row)?.let { v ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, state.style.plain(v)))) }
                }
            }) { state.activate(row) }
            .padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (choice?.badge.isNullOrEmpty().not()) Text(choice?.badge.orEmpty(), Modifier.padding(end = 10.dp), fontSize = 28.sp)
            Row(Modifier.clip(CircleShape).background(CalcColors.Key).clickable { onPick(row) }.padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(state.codes[row], fontSize = 18.sp)
                Icon(Icons.Outlined.UnfoldMore, stringResource(R.string.choose), Modifier.padding(start = 2.dp).size(18.dp), tint = CalcColors.Muted)
            }
            if (loading && !active) FamiliaSkeleton(Modifier.weight(1f).padding(start = 48.dp).height(28.dp))
            else Text(state.shown(row), Modifier.weight(1f).padding(start = 12.dp), fontSize = 28.sp, maxLines = 1, overflow = TextOverflow.StartEllipsis,
                textAlign = TextAlign.End, color = if (active) CalcColors.Accent else CalcColors.Text, style = TABULAR)
        }
    }
}

/** The footer line (or the 15-digit warning) and the quick actions, «Pegar» always among them. */
@Composable fun ConverterFooter(state: ConverterState, footer: String, actions: List<Pair<String, () -> Unit>>) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val line = if (state.full) stringResource(R.string.converter_full) else footer
    if (line.isNotEmpty()) Text(line, Modifier.fillMaxWidth().padding(top = 12.dp), color = if (state.full) CalcColors.Error else CalcColors.Muted,
        fontSize = 13.sp, textAlign = TextAlign.Center)
    val paste = stringResource(R.string.paste) to {
        scope.launch { clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.let { state.paste(it.toString()) } }
        Unit
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        (actions + paste).forEach { (label, action) ->
            AssistChip(action, { Text(label) }, shape = CircleShape, border = null,
                colors = AssistChipDefaults.assistChipColors(containerColor = CalcColors.Chip, labelColor = CalcColors.Text))
        }
    }
}

/**
 * The sheet to pick a code: chips when the choices are few (units), else a search field, the codes used last, a row of
 * initials that jumps the list to a letter, and the list.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable fun PickerSheet(choices: List<Choice>, current: String, recent: List<String>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    ModalBottomSheet(onDismiss, containerColor = CalcColors.Chip, dragHandle = { BottomSheetDefaults.DragHandle(color = CalcColors.Muted) }) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp)) {
            Text(stringResource(R.string.choose), Modifier.padding(bottom = 12.dp), fontSize = 18.sp)
            if (choices.size <= FEW) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                choices.forEach { choice -> CodeChip(choice.code, choice.code == current) { onPick(choice.code) } }
            } else {
                OutlinedTextField(query, { query = it.take(30) }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape,
                    placeholder = { Text(stringResource(R.string.picker_search)) }, leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CalcColors.Accent, cursorColor = CalcColors.Accent))
                val shown = choices.filter { query.isBlank() || it.code.contains(query.trim(), true) || it.name.contains(query.trim(), true) }
                val used = recent.filter { code -> choices.any { it.code == code } }
                if (query.isBlank() && used.isNotEmpty()) {
                    Text(stringResource(R.string.picker_recent), Modifier.padding(top = 12.dp, bottom = 6.dp), color = CalcColors.Muted, fontSize = 13.sp)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        used.forEach { code -> CodeChip(code, code == current) { onPick(code) } }
                    }
                }
                val list = rememberLazyListState()
                val scope = rememberCoroutineScope()
                val initials = shown.map { it.code.first() }.distinct()
                if (initials.size > 1) Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    initials.forEach { letter ->
                        Text(letter.toString(), Modifier.clip(CircleShape).clickable {
                            scope.launch { list.scrollToItem(shown.indexOfFirst { it.code.first() == letter }.coerceAtLeast(0)) }
                        }.padding(horizontal = 9.dp, vertical = 6.dp), color = CalcColors.Accent, fontSize = 14.sp)
                    }
                }
                LazyColumn(Modifier.padding(top = 8.dp).heightIn(max = 420.dp), state = list) {
                    items(shown, key = { it.code }) { choice ->
                        val on = choice.code == current
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (on) CalcColors.Accent.copy(alpha = .16f) else Color.Transparent)
                            .clickable { onPick(choice.code) }.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(choice.badge, Modifier.width(44.dp), fontSize = 22.sp)
                            Column(Modifier.weight(1f)) { Text(choice.code); Text(choice.name, color = CalcColors.Muted, fontSize = 13.sp) }
                            if (on) Icon(Icons.Outlined.Check, null, tint = CalcColors.Accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun CodeChip(code: String, on: Boolean, onClick: () -> Unit) =
    Text(code, Modifier.clip(CircleShape).background(if (on) CalcColors.Accent else CalcColors.Key).clickable(onClick = onClick)
        .padding(horizontal = 18.dp, vertical = 10.dp), color = if (on) CalcColors.OnAccent else CalcColors.Text, fontSize = 16.sp)

/** Up to this many choices show as chips; more get the search and the list. */
private const val FEW = 16

/**
 * 7 8 9 | AC (tall) · 4 5 6 · 1 2 3 | ⌫ (tall, hold to clear) · 00 0 , — as on a converter. With [ConverterState.signed]
 * (temperatures) «±» replaces «00», so −40 °C can be typed.
 */
@Composable fun ConverterKeypad(state: ConverterState, modifier: Modifier) {
    val gap = 12.dp
    val decimal = numberStyle().decimal.toString()
    val haptic = LocalHapticFeedback.current
    val sign = stringResource(R.string.key_sign)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(gap)) {
        Column(Modifier.weight(3f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
            listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3"), listOf(if (state.signed) "±" else "00", "0", ",")).forEach { row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { key ->
                        val label = if (key == ",") decimal else key
                        Pad(label, Modifier.weight(1f).fillMaxHeight().then(if (key == "±") Modifier.semantics { contentDescription = sign } else Modifier),
                            CalcColors.Key) { state.type(key) }
                    }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
            Pad("AC", Modifier.weight(1f).fillMaxWidth(), CalcColors.Operator, state::clear)
            Box(Modifier.weight(1f).fillMaxWidth().clip(CircleShape).background(CalcColors.Operator)
                .combinedClickable(onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); state.clear() }, onClick = state::back),
                contentAlignment = Alignment.Center) { Icon(Icons.AutoMirrored.Outlined.Backspace, stringResource(R.string.key_back), tint = Color.White) }
        }
    }
}

@Composable private fun Pad(label: String, modifier: Modifier, color: Color, onClick: () -> Unit) {
    Box(modifier.clip(CircleShape).background(color).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, color = Color.White, fontSize = 30.sp)
    }
}
