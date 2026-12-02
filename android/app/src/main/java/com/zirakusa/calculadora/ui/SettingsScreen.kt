package com.zirakusa.calculadora.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.IconCard
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.data.Languages
import com.zirakusa.calculadora.data.SettingsSearch
import com.zirakusa.calculadora.mcp.McpMode

/** One setting: its title and the words it is found by (also in each language's strings). [card]: drawn inside a card. */
private class SettingItem(val title: Int, val keywords: Int, val card: Boolean = true, val content: @Composable ColumnScope.() -> Unit)

private class SettingSection(val title: Int, val items: List<SettingItem>)

/**
 * Menú › Ajustes: a search bar on top («Buscar un ajuste…», with a clear button) that filters as you type by title and
 * related words; then Apariencia (theme, accent, letters, icon — from Stone's «Temas y personalización»), General
 * (language, history) and Conexiones (Modo MCP).
 */
@Composable fun SettingsScreen(language: String, onLanguage: (String) -> Unit, historyCount: Int, onClearHistory: () -> Unit,
    onMcp: () -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val sections = listOf(
        SettingSection(R.string.settings_section_look, listOf(
            SettingItem(R.string.settings_theme, R.string.kw_theme) { ThemeGrid() },
            SettingItem(R.string.custom_accent, R.string.kw_accent) { AccentPicker() },
            SettingItem(R.string.custom_font_size, R.string.kw_font) { FontSizeSlider() },
            SettingItem(R.string.icon_title, R.string.kw_icon, card = false) {
                IconCard(CalcColors.Chip, CalcColors.Text, CalcColors.Muted, CalcColors.Accent)
            },
            SettingItem(R.string.custom_reset, R.string.kw_reset, card = false) {
                OutlinedButton(CalcLook::reset, Modifier.fillMaxWidth(), border = BorderStroke(1.dp, CalcColors.Error.copy(alpha = .35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CalcColors.Error.copy(alpha = .85f))) { Text(stringResource(R.string.custom_reset)) }
            },
        )),
        SettingSection(R.string.settings_section_general, listOf(
            SettingItem(R.string.settings_language, R.string.kw_language) { LanguagePicker(language, onLanguage) },
            SettingItem(R.string.history, R.string.kw_history) { HistorySetting(historyCount, onClearHistory) },
        )),
        SettingSection(R.string.settings_section_connections, listOf(
            SettingItem(R.string.mcp_title, R.string.kw_mcp, card = false) { McpRow(onMcp) },
        )),
    )
    Column(Modifier.fillMaxSize().background(CalcColors.Background).systemBarsPadding().imePadding().padding(horizontal = 16.dp)
        .verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Round(Icons.AutoMirrored.Outlined.ArrowBack, R.string.back, onClick = onBack)
            Text(stringResource(R.string.settings), Modifier.padding(start = 16.dp), fontSize = 22.sp)
        }
        SearchBar(query) { query = it }
        var shown = 0
        sections.forEach { section ->
            val sectionTitle = stringResource(section.title)
            val visible = section.items.filter { SettingsSearch.matches(query, stringResource(it.title), stringResource(it.keywords), sectionTitle) }
            if (visible.isEmpty()) return@forEach
            shown += visible.size
            Text(sectionTitle.uppercase(), Modifier.padding(start = 8.dp, top = 8.dp), color = CalcColors.Accent, fontSize = 12.sp)
            visible.forEach { item ->
                if (item.card) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(CalcColors.Chip).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(item.title), fontSize = 18.sp)
                    item.content(this)
                } else item.content(this)
            }
        }
        if (shown == 0) Text(stringResource(R.string.settings_no_match, query.trim()), Modifier.fillMaxWidth().padding(24.dp), color = CalcColors.Muted)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable private fun SearchBar(query: String, onQuery: (String) -> Unit) =
    OutlinedTextField(query, { onQuery(it.take(SettingsSearch.MAX_LENGTH)) }, Modifier.fillMaxWidth(), singleLine = true,
        shape = CircleShape, placeholder = { Text(stringResource(R.string.settings_search_hint)) },
        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = CalcColors.Muted) },
        trailingIcon = { if (query.isNotEmpty()) IconButton({ onQuery("") }) { Icon(Icons.Outlined.Close, stringResource(R.string.clear_search)) } },
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CalcColors.Accent, cursorColor = CalcColors.Accent,
            unfocusedContainerColor = CalcColors.Chip, focusedContainerColor = CalcColors.Chip, unfocusedBorderColor = CalcColors.Chip))

/** Stone's language list: the names in their own language; the app opens again in the chosen one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun LanguagePicker(language: String, onLanguage: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Languages.all.forEach { (code, name) ->
            FilterChip(language == code, { if (code != language) onLanguage(code) }, { Text(name) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CalcColors.Accent, selectedLabelColor = CalcColors.OnAccent))
        }
    }
    Text(stringResource(R.string.settings_language_hint), fontSize = 12.sp, color = CalcColors.Muted)
}

@Composable private fun HistorySetting(count: Int, onClear: () -> Unit) {
    var asking by remember { mutableStateOf(false) }
    Text(if (count == 0) stringResource(R.string.history_empty) else pluralStringResource(R.plurals.history_count, count, count),
        fontSize = 14.sp, color = CalcColors.Muted)
    OutlinedButton({ asking = true }, enabled = count > 0) { Text(stringResource(R.string.settings_history_clear)) }
    if (asking) AlertDialog({ asking = false }, title = { Text(stringResource(R.string.settings_history_clear_title)) },
        text = { Text(stringResource(R.string.settings_history_clear_text)) },
        confirmButton = { TextButton({ asking = false; onClear() }) { Text(stringResource(R.string.history_clear), color = CalcColors.Error) } },
        dismissButton = { TextButton({ asking = false }) { Text(stringResource(R.string.cancel)) } })
}

@Composable private fun McpRow(onMcp: () -> Unit) {
    val on = McpMode.active || McpMode.localMcp
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(CalcColors.Chip).clickable(onClick = onMcp).padding(20.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.mcp_title), fontSize = 18.sp)
            Text(stringResource(if (on) R.string.mcp_active else R.string.menu_off), fontSize = 13.sp, color = if (on) CalcColors.Accent else CalcColors.Muted)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = CalcColors.Muted)
    }
}
