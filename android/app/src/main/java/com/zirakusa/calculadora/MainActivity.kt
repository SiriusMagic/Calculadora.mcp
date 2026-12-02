package com.zirakusa.calculadora

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.zirakusa.calculadora.data.AppLanguages
import com.zirakusa.calculadora.data.PrefsHistory
import com.zirakusa.calculadora.data.RatesSource
import com.zirakusa.calculadora.floating.FloatingService
import com.zirakusa.calculadora.mcp.McpMode
import com.zirakusa.calculadora.ui.CalcColors
import com.zirakusa.calculadora.ui.CalcLook
import com.zirakusa.familia.Familia
import com.zirakusa.familia.FamiliaApp
import com.zirakusa.familia.FamiliaColors
import com.zirakusa.familia.FamiliaHost
import com.zirakusa.calculadora.ui.CalcTheme
import com.zirakusa.calculadora.ui.CalculatorScreen
import com.zirakusa.calculadora.ui.CalculatorState
import com.zirakusa.calculadora.ui.McpScreen
import com.zirakusa.calculadora.ui.MenuSheet
import com.zirakusa.calculadora.ui.Route
import com.zirakusa.calculadora.ui.SettingsScreen
import com.zirakusa.calculadora.ui.convert.CurrencyScreen
import com.zirakusa.calculadora.ui.convert.UnitsScreen
import com.zirakusa.calculadora.ui.pro.ProScreen
import com.zirakusa.calculadora.ui.pro.ProfessionsScreen
import com.zirakusa.calculadora.ui.pro.ProTool
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private fun copyLink(link: String) {
        getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(android.content.ClipData.newPlainText("Calculadora MCP", link))
        android.widget.Toast.makeText(this, R.string.copied, android.widget.Toast.LENGTH_SHORT).show()
    }

    /** «Ir al Hub»: copies the hub's link (in case it must be pasted) and opens the Gateway Hub app. */
    private fun goToHub() {
        getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(android.content.ClipData.newPlainText("Calculadora › Gateway Hub", McpMode.hubLink()))
        val open = packageManager.getLaunchIntentForPackage("com.zirakusa.gatewayhub")
        if (open != null) startActivity(open) else android.widget.Toast.makeText(this, R.string.mcp_paste_in_hub, android.widget.Toast.LENGTH_LONG).show()
    }

    /** The language chosen in Ajustes › Idioma (as in Stone). */
    override fun attachBaseContext(newBase: android.content.Context) = super.attachBaseContext(AppLanguages.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppIcon.load(this)
        CalcLook.load(this)
        Familia.load(this)
        enableEdgeToEdge()
        val history = PrefsHistory(this)
        val rates = RatesSource(this)
        McpMode.load(this)
        setContent {
            CalcTheme { FamiliaHost(familia(), calcColors()) {
                val state = remember { CalculatorState(history) }
                // calc_type (Modo MCP) writes on this screen while it is open.
                DisposableEffect(state) { McpMode.screen = state; onDispose { McpMode.screen = null } }
                var route by rememberSaveable { mutableStateOf(Route.CALCULATOR) }
                val drawer = rememberDrawerState(DrawerValue.Closed)
                val scope = rememberCoroutineScope()
                // The menu snaps shut so it is closed when the calculator comes back.
                val go: (String) -> Unit = { to -> scope.launch { drawer.snapTo(DrawerValue.Closed); route = to } }
                LifecycleResumeEffect(Unit) { state.reloadHistory(); onPauseOrDispose { state.keepUnsaved() } } // the floating window adds to it too; leaving keeps an unsaved result
                BackHandler(drawer.isOpen) { scope.launch { drawer.close() } }
                // A tool opened from the Profesiones cards goes back to them, Modo MCP opened from Ajustes back to Ajustes;
                // anything opened from the menu, to the calculator.
                var parent by rememberSaveable { mutableStateOf(Route.CALCULATOR) }
                val back = { route = if (Route.proTool(route) != null || route == Route.MCP) parent.also { parent = Route.CALCULATOR } else Route.CALCULATOR }
                BackHandler(!drawer.isOpen && route != Route.CALCULATOR) { back() }
                val open: (String, String) -> Unit = { from, to -> parent = from; go(to) }
                val openTool: (String, ProTool) -> Unit = { from, tool -> open(from, Route.pro(tool)) }
                when (route) {
                    Route.CALCULATOR -> ModalNavigationDrawer({ MenuSheet { to -> open(Route.CALCULATOR, to) } }, drawerState = drawer) {
                        // Σ long press: the same shortcuts as the menu's, one tap closer.
                        val quick = listOf(stringResource(R.string.currency) to { go(Route.CURRENCY) }, stringResource(R.string.units) to { go(Route.UNITS) },
                            stringResource(R.string.pro_voltage_drop) to { openTool(Route.CALCULATOR, ProTool.VOLTAGE_DROP) },
                            stringResource(R.string.menu_professions) to { go(Route.PROFESSIONS) }, stringResource(R.string.settings) to { go(Route.SETTINGS) })
                        CalculatorScreen(state,
                            // Like the phone: the calculator becomes a small window and you go back to what you were doing.
                            onFloat = { if (FloatingService.open(this)) moveTaskToBack(true) },
                            onMenu = { scope.launch { drawer.open() } }, quick = quick)
                    }
                    Route.CURRENCY -> CurrencyScreen(rates, back)
                    Route.UNITS -> UnitsScreen(back)
                    Route.MCP -> McpScreen(::copyLink, ::goToHub, back)
                    Route.SETTINGS -> SettingsScreen(state.history.size, state::clearHistory, { open(Route.SETTINGS, Route.MCP) }, back)
                    Route.PROFESSIONS -> ProfessionsScreen({ openTool(Route.PROFESSIONS, it) }, back)
                    else -> Route.proTool(route)?.let { ProScreen(it, back) } ?: LaunchedEffect(route) { route = Route.CALCULATOR }
                }
            } }
        }
    }

    /** The calculator for the family's shared settings (module `familia`): it ships all six languages and its own letter size. */
    private fun familia() = FamiliaApp(getString(R.string.app_name), BuildConfig.VERSION_NAME, "SiriusMagic/calculadora.mcp",
        getString(R.string.privacy_text), AppLanguages.codes, letterSize = false)
}

/** The calculator's colours, for the shared screens. */
@androidx.compose.runtime.Composable private fun calcColors() = FamiliaColors(CalcColors.Background, CalcColors.Chip, CalcColors.Key, CalcColors.Text,
    CalcColors.Muted, CalcColors.Accent, CalcColors.OnAccent, danger = CalcColors.Error)
