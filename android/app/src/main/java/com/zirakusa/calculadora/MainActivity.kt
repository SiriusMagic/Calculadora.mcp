package com.zirakusa.calculadora

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.zirakusa.calculadora.data.AppLanguages
import com.zirakusa.calculadora.data.PrefsHistory
import com.zirakusa.calculadora.data.RatesSource
import com.zirakusa.calculadora.floating.FloatingService
import com.zirakusa.calculadora.mcp.CalcMcp
import com.zirakusa.calculadora.ui.CalcColors
import com.zirakusa.calculadora.ui.CalcLook
import com.zirakusa.familia.Familia
import com.zirakusa.familia.FamiliaApp
import com.zirakusa.familia.FamiliaColors
import com.zirakusa.familia.FamiliaHost
import com.zirakusa.calculadora.ui.CalcTheme
import com.zirakusa.calculadora.ui.CalculatorScreen
import com.zirakusa.calculadora.ui.CalculatorState
import com.zirakusa.calculadora.ui.Mode
import com.zirakusa.calculadora.ui.ModesScreen
import com.zirakusa.calculadora.ui.Route
import com.zirakusa.calculadora.ui.SettingsScreen
import com.zirakusa.calculadora.ui.convert.CurrencyScreen
import com.zirakusa.calculadora.ui.convert.UnitsScreen
import com.zirakusa.calculadora.ui.pro.ProScreen
import com.zirakusa.calculadora.ui.pro.ProfessionsScreen

class MainActivity : ComponentActivity() {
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
        CalcMcp.load(this)
        setContent {
            CalcTheme { FamiliaHost(familia(), calcColors()) {
                val state = remember { CalculatorState(history) }
                // calc_type (from Arka) writes on this screen while it is open.
                DisposableEffect(state) { CalcMcp.screen = state; onDispose { CalcMcp.screen = null } }
                var route by rememberSaveable { mutableStateOf(Route.CALCULATOR) }
                LifecycleResumeEffect(Unit) { state.reloadHistory(); onPauseOrDispose { state.keepUnsaved() } } // the floating window adds to it too; leaving keeps an unsaved result
                // A tool opened from Oficios goes back to Oficios, Ajustes back to the mode it was opened from; a mode, to the calculator.
                var parent by rememberSaveable { mutableStateOf(Route.CALCULATOR) }
                val back = { route = if (Route.proTool(route) != null || route == Route.SETTINGS) parent.also { parent = Route.CALCULATOR } else Route.CALCULATOR }
                BackHandler(route != Route.CALCULATOR) { back() }
                val mode = Mode.of(route)
                when {
                    // The four modes side by side: swipe or tap the rail (no side menu since 0.15.0).
                    mode != null -> ModesScreen(mode, { route = it.route }, { parent = route; route = Route.SETTINGS }) { page ->
                        when (page) {
                            // Like the phone: the calculator becomes a small window and you go back to what you were doing.
                            Mode.CALC -> CalculatorScreen(state, onFloat = { if (FloatingService.open(this)) moveTaskToBack(true) })
                            Mode.CURRENCY -> CurrencyScreen(rates)
                            Mode.UNITS -> UnitsScreen()
                            Mode.TRADES -> ProfessionsScreen({ tool -> parent = Route.PROFESSIONS; route = Route.pro(tool) })
                        }
                    }
                    route == Route.SETTINGS -> SettingsScreen(state.history.size, state::clearHistory, back)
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
