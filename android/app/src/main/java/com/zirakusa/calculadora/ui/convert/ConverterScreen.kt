package com.zirakusa.calculadora.ui.convert

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.ui.CalcColors
import com.zirakusa.calculadora.ui.Round
import com.zirakusa.calculadora.ui.TABULAR
import com.zirakusa.familia.ui.FamiliaSkeleton

/** One choice in a row's list: its code, what it is called, and a badge (a flag, a symbol). */
data class Choice(val code: String, val name: String, val badge: String)

/**
 * Shared by the currency and unit converters: rows, a footer line, quick actions as chips (no ⋮ menu since 0.15.0) and the
 * converter keypad. Tapping a row's code opens a sheet from below to pick another: a grid of chips when there are few
 * (units), a search field and a list when there are many (currencies). [onBack] null: shown as a mode, with no header.
 * While [loading] (the first download of the rates) the other rows show the silhouette of their amount instead of «—».
 */
@Composable fun ConverterScreen(title: String, state: ConverterState, choices: List<Choice>, footer: String,
    actions: List<Pair<String, () -> Unit>>, onBack: (() -> Unit)?, top: @Composable () -> Unit = {}, loading: Boolean = false) {
    var picking by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize().background(CalcColors.Background).systemBarsPadding().padding(16.dp)) {
        if (onBack != null) Row(verticalAlignment = Alignment.CenterVertically) {
            Round(Icons.AutoMirrored.Outlined.ArrowBack, R.string.back, onClick = onBack)
            Text(title, Modifier.weight(1f).padding(horizontal = 16.dp), fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        top()
        state.codes.indices.forEach { row ->
            val choice = choices.firstOrNull { it.code == state.codes[row] }
            val active = row == state.active
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(20.dp))
                .background(if (active) CalcColors.Chip else Color.Transparent).clickable { state.activate(row) }
                .padding(horizontal = 10.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (choice?.badge.isNullOrEmpty().not()) Text(choice?.badge.orEmpty(), Modifier.padding(end = 10.dp), fontSize = 28.sp)
                Row(Modifier.clip(CircleShape).background(CalcColors.Key).clickable { picking = row }.padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(state.codes[row], fontSize = 18.sp)
                    Icon(Icons.Outlined.UnfoldMore, stringResource(R.string.choose), Modifier.padding(start = 2.dp).size(18.dp), tint = CalcColors.Muted)
                }
                if (loading && !active) FamiliaSkeleton(Modifier.weight(1f).padding(start = 48.dp).height(28.dp))
                else Text(state.shown(row), Modifier.weight(1f).padding(start = 12.dp), fontSize = 30.sp, maxLines = 1, overflow = TextOverflow.StartEllipsis,
                    textAlign = TextAlign.End, color = if (active) CalcColors.Accent else CalcColors.Text, style = TABULAR)
            }
        }
        Spacer(Modifier.weight(1f))
        if (footer.isNotEmpty()) Text(footer, Modifier.fillMaxWidth().padding(top = 12.dp), color = CalcColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        if (actions.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            actions.forEach { (label, action) ->
                AssistChip(action, { Text(label) }, shape = CircleShape, border = null,
                    colors = AssistChipDefaults.assistChipColors(containerColor = CalcColors.Chip, labelColor = CalcColors.Text))
            }
        }
        Spacer(Modifier.height(8.dp))
        ConverterKeypad(state, Modifier.fillMaxWidth().fillMaxHeight(.58f))
    }
    picking?.let { row ->
        PickerSheet(choices, state.codes[row], { state.pick(row, it); picking = null }) { picking = null }
    }
}

/** The sheet that replaces the old drop-down list: chips when the choices are few, search and a list when they are many. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable private fun PickerSheet(choices: List<Choice>, current: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    ModalBottomSheet(onDismiss, containerColor = CalcColors.Chip, dragHandle = { BottomSheetDefaults.DragHandle(color = CalcColors.Muted) }) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp)) {
            Text(stringResource(R.string.choose), Modifier.padding(bottom = 12.dp), fontSize = 18.sp)
            if (choices.size <= FEW) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                choices.forEach { choice ->
                    val on = choice.code == current
                    Text(choice.code, Modifier.clip(CircleShape).background(if (on) CalcColors.Accent else CalcColors.Key).clickable { onPick(choice.code) }
                        .padding(horizontal = 18.dp, vertical = 10.dp), color = if (on) CalcColors.OnAccent else CalcColors.Text, fontSize = 16.sp)
                }
            } else {
                OutlinedTextField(query, { query = it.take(30) }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape,
                    placeholder = { Text(stringResource(R.string.picker_search)) }, leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CalcColors.Accent, cursorColor = CalcColors.Accent))
                val shown = choices.filter { query.isBlank() || it.code.contains(query.trim(), true) || it.name.contains(query.trim(), true) }
                LazyColumn(Modifier.padding(top = 8.dp).heightIn(max = 460.dp)) {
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

/** Up to this many choices show as chips; more get the search and the list. */
private const val FEW = 16

/** 7 8 9 | AC (tall) · 4 5 6 · 1 2 3 | ⌫ (tall) · 00 0 , — as on the phone's converter. */
@Composable private fun ConverterKeypad(state: ConverterState, modifier: Modifier) {
    val gap = 12.dp
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(gap)) {
        Column(Modifier.weight(3f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
            listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3"), listOf("00", "0", ",")).forEach { row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { label -> Pad(label, Modifier.weight(1f).fillMaxHeight(), CalcColors.Key) { state.type(label) } }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
            Pad("AC", Modifier.weight(1f).fillMaxWidth(), CalcColors.Operator, state::clear)
            Box(Modifier.weight(1f).fillMaxWidth().clip(CircleShape).background(CalcColors.Operator).clickable(onClick = state::back),
                contentAlignment = Alignment.Center) { Icon(Icons.AutoMirrored.Outlined.Backspace, stringResource(R.string.key_back), tint = Color.White) }
        }
    }
}

@Composable private fun Pad(label: String, modifier: Modifier, color: Color, onClick: () -> Unit) {
    Box(modifier.clip(CircleShape).background(color).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, color = Color.White, fontSize = 30.sp)
    }
}
