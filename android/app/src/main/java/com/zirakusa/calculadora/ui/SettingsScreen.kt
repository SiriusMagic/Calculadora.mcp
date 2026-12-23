package com.zirakusa.calculadora.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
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
import com.zirakusa.familia.hub.HubIpc
import com.zirakusa.familia.SettingsSearch
import com.zirakusa.familia.ui.FamiliaMcp
import com.zirakusa.familia.ui.FamiliaPage
import com.zirakusa.familia.ui.FamiliaPageScreen
import com.zirakusa.familia.ui.FamiliaSettingsRows
import com.zirakusa.familia.ui.LookCard
import com.zirakusa.familia.ui.LookPage
import com.zirakusa.familia.ui.familiaSections

/**
 * Menú › Ajustes: a search bar on top («Buscar un ajuste…», with a clear button) that filters as you type; then the
 * calculator's own General › Historial and the family's settings, as in Stone (module `familia`): Temas y
 * personalización, Pantalla inmersiva, Idioma, Conexión IPC con Gateway Hub, Opiniones y sugerencias and Sobre
 * Calculadora. A shared page opens over the list; back returns to it.
 */
@Composable fun SettingsScreen(historyCount: Int, onClearHistory: () -> Unit, openHub: Boolean = false, onHubOpened: () -> Unit = {}, onBack: () -> Unit) {
    var page by rememberSaveable { mutableStateOf<FamiliaPage?>(null) }
    // Arka asked for the connection: its page, where only the person turns it on.
    androidx.compose.runtime.LaunchedEffect(openHub) { if (openHub) { page = FamiliaPage.HUB; onHubOpened() } }
    page?.let { shown ->
        FamiliaPageScreen(shown, { page = it }) {
            LookPage(theme = { ThemeGrid() }, accent = { AccentPicker() },
                icon = { IconCard(CalcColors.Chip, CalcColors.Text, CalcColors.Muted, CalcColors.Accent) },
                extra = { LookCard(stringResource(R.string.custom_font_size)) { FontSizeSlider() } }, onReset = CalcLook::reset)
        }
        return
    }
    var query by rememberSaveable { mutableStateOf("") }
    val on = HubIpc.enabled
    val sections = familiaSections({ page = it }, FamiliaMcp(on, stringResource(if (on) R.string.mcp_active else R.string.menu_off), ipc = true) { page = FamiliaPage.HUB })
    val historyTitle = stringResource(R.string.history)
    val general = stringResource(R.string.settings_section_general)
    val showHistory = SettingsSearch.matches(query, historyTitle, stringResource(R.string.kw_history), general)
    Column(Modifier.fillMaxSize().background(CalcColors.Background).systemBarsPadding().imePadding().padding(horizontal = 16.dp)
        .verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Round(Icons.AutoMirrored.Outlined.ArrowBack, R.string.back, onClick = onBack)
            Text(stringResource(R.string.settings), Modifier.padding(start = 16.dp), fontSize = 22.sp)
        }
        SearchBar(query) { query = it }
        if (showHistory) {
            Text(general, Modifier.padding(start = 20.dp, top = 10.dp), color = CalcColors.Accent, fontSize = 14.sp)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(CalcColors.Chip).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(historyTitle, fontSize = 18.sp)
                HistorySetting(historyCount, onClearHistory)
            }
        }
        FamiliaSettingsRows(sections, query)
        if (!showHistory && sections.all { it.visible(query).isEmpty() })
            Text(stringResource(R.string.settings_no_match, query.trim()), Modifier.fillMaxWidth().padding(24.dp), color = CalcColors.Muted)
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
