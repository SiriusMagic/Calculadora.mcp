package com.zirakusa.calculadora.ui.convert

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.data.UnitChoices
import com.zirakusa.calculadora.engine.Category
import com.zirakusa.calculadora.engine.Units
import com.zirakusa.calculadora.ui.CalcColors
import com.zirakusa.calculadora.ui.numberStyle
import kotlinx.coroutines.launch

/**
 * Conversor de unidades: one tab per category on top (tap one, or swipe the rows sideways to the next), three rows of
 * units and the converter keypad. The units of each row are remembered by category, and so is the category last open.
 * Temperatures take negative values («±»). Works offline. [onBack] null: no header.
 */
@Composable fun UnitsScreen(choices: UnitChoices = remember { UnitChoices.InMemory() }, onBack: (() -> Unit)? = null) {
    val start = Category.entries.firstOrNull { it.name == choices.category } ?: Category.LENGTH
    val pager = rememberPagerState(start.ordinal) { Category.entries.size }
    val scope = rememberCoroutineScope()
    val style = numberStyle()
    val states = remember { mutableMapOf<Category, ConverterState>() }
    fun stateOf(c: Category) = states.getOrPut(c) { unitState(c, choices) }.also { it.style = style }
    val category = Category.entries[pager.currentPage]
    val tabs = rememberLazyListState()
    LaunchedEffect(pager.currentPage) { choices.category = category.name; tabs.animateScrollToItem((pager.currentPage - 1).coerceAtLeast(0)) }
    var picking by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize().background(CalcColors.Background).systemBarsPadding().padding(16.dp)) {
        if (onBack != null) ConverterHeader(stringResource(R.string.units), onBack)
        LazyRow(Modifier.padding(top = 4.dp, bottom = 8.dp), state = tabs, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(Category.entries) { i, c ->
                FilterChip(i == pager.currentPage, { scope.launch { pager.animateScrollToPage(i) } }, { Text(stringResource(categoryName(c))) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CalcColors.Accent, selectedLabelColor = CalcColors.OnAccent))
            }
        }
        HorizontalPager(pager, Modifier.fillMaxWidth().weight(1f), verticalAlignment = androidx.compose.ui.Alignment.Top) { page ->
            Column { ConverterRows(stateOf(Category.entries[page]), Category.entries[page].units.map { Choice(it.symbol, it.symbol, "") }) { picking = it } }
        }
        val state = stateOf(category)
        ConverterFooter(state, "", emptyList())
        ConverterKeypad(state, Modifier.fillMaxWidth().fillMaxHeight(.55f))
    }
    picking?.let { row ->
        val state = stateOf(category)
        PickerSheet(category.units.map { Choice(it.symbol, it.symbol, "") }, state.codes[row], emptyList(),
            { state.pick(row, it); choices.save(category.name, state.codes); picking = null }) { picking = null }
    }
}

/** A category's rows: the remembered units (if they still exist), else its first three. */
fun unitState(category: Category, choices: UnitChoices): ConverterState {
    val symbols = category.units.map { it.symbol }
    val saved = choices.units(category.name)?.takeIf { it.size == 3 && symbols.containsAll(it) }
    return ConverterState(saved ?: symbols.take(3), 15, signed = category == Category.TEMPERATURE, format = Units::format) { a, f, t ->
        Units.convert(a, category.unit(f), category.unit(t))
    }
}

fun categoryName(c: Category) = when (c) {
    Category.LENGTH -> R.string.unit_length; Category.MASS -> R.string.unit_mass; Category.TEMPERATURE -> R.string.unit_temperature
    Category.AREA -> R.string.unit_area; Category.VOLUME -> R.string.unit_volume; Category.SPEED -> R.string.unit_speed
    Category.DATA -> R.string.unit_data; Category.TIME -> R.string.unit_time
}
