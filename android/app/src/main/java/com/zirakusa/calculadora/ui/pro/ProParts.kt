package com.zirakusa.calculadora.ui.pro

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.ui.CalcColors
import com.zirakusa.calculadora.ui.Round

/** The frame every Profesiones tool shares: back, title, trade, and a compact scrolling form. [onBack] null: no back (a mode). */
@Composable internal fun ProFrame(title: Int, trade: Int, onBack: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().background(CalcColors.Background).systemBarsPadding().imePadding().padding(horizontal = 16.dp)
        .verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) Round(Icons.AutoMirrored.Outlined.ArrowBack, R.string.back, onClick = onBack)
            Column(Modifier.padding(start = if (onBack != null) 16.dp else 4.dp)) {
                Text(stringResource(title), fontSize = 22.sp)
                Text(stringResource(trade), color = CalcColors.Muted, fontSize = 13.sp)
            }
        }
        content()
        Spacer(Modifier.height(16.dp))
    }

/** The result card. */
@Composable internal fun ProCard(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(CalcColors.Chip).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)

/** A small titled group of the form. */
@Composable internal fun ProSection(title: Int, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(title), fontSize = 14.sp, color = CalcColors.Muted)
        content()
    }

/** A number field (digits, «,» and «.»), with its unit at the end; [isError] marks it red (its message goes right under it). */
@Composable internal fun ProField(value: String, onChange: (String) -> Unit, placeholder: Int, unit: String, modifier: Modifier = Modifier,
                                  isError: Boolean = false) =
    OutlinedTextField(value, { onChange(it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(12)) }, modifier.fillMaxWidth(),
        singleLine = true, isError = isError, placeholder = { Text(stringResource(placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        suffix = { Text(unit, color = CalcColors.Muted) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CalcColors.Accent, cursorColor = CalcColors.Accent))

/** A short text field (a brand, a model). */
@Composable internal fun ProText(value: String, onChange: (String) -> Unit, placeholder: Int, modifier: Modifier = Modifier) =
    OutlinedTextField(value, { onChange(it.replace("\n", "").take(40)) }, modifier.fillMaxWidth(), singleLine = true,
        placeholder = { Text(stringResource(placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CalcColors.Accent, cursorColor = CalcColors.Accent))

/** A choice chip in the accent colour. */
@Composable internal fun ProPick(on: Boolean, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    FilterChip(on, onClick, { Text(label, Modifier.fillMaxWidth(), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) },
        modifier, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CalcColors.Accent, selectedLabelColor = CalcColors.OnAccent))

/** Chips in one line that scrolls sideways when they do not fit (instead of wrapping and pushing the form down). */
@Composable internal fun ProChipRow(content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically, content = content)

/** Chips in [columns] equal columns (the gauges: two per row). */
@Composable internal fun <T> ProGrid(items: List<T>, columns: Int = 2, cell: @Composable (T, Modifier) -> Unit) =
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        items.chunked(columns).forEach { row ->
            // Cells of a row share the tallest one's height (the trade cards line up).
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { cell(it, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

/** A label above a value (the result's figures). */
@Composable internal fun ProFigure(label: Int, value: String, modifier: Modifier) = Column(modifier) {
    Text(stringResource(label), fontSize = 12.sp, color = CalcColors.Muted)
    Text(value, fontSize = 18.sp)
}
