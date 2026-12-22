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
import com.zirakusa.calculadora.data.PrefsCalcMemory
import com.zirakusa.calculadora.data.PrefsHistory
import com.zirakusa.calculadora.data.PrefsUnitChoices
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
import com.zirakusa.calculadora.ui.Place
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
        val memory = PrefsCalcMemory(this)
        val rates = RatesSource(this)
        val units = PrefsUnitChoices(this)
        CalcMcp.load(this)
        setContent {
            CalcTheme { FamiliaHost(familia(), calcColors()) {
                // The expression and degrees/radians come back after turning the phone or coming back later.
                val state = remember { CalculatorState(history, memory = memory) }
                // calc_type (from Arka) writes on this screen while it is open.
                DisposableEffect(state) { CalcMcp.screen = state; onDispose { CalcMcp.screen = null } }
                var route by rememberSaveable { mutableStateOf(Route.CALCULATOR) }
                LifecycleResumeEffect(Unit) { state.reloadHistory(); onPauseOrDispose { state.keepUnsaved() } } // the floating window adds to it too; leaving keeps an unsaved result
                // A tool of Oficios goes back to Oficios; everything else back to the calculator.
                val back = { route = if (Route.proTool(route) != null) Route.PROFESSIONS else Route.CALCULATOR }
                BackHandler(route != Route.CALCULATOR) { back() }
                when {
                    route == Route.CALCULATOR -> {
                        // Like the phone: the calculator becomes a small window and you go back to what you were doing.
                        CalculatorScreen(state, onFloat = { if (FloatingService.open(this)) moveTaskToBack(true) }) { place ->
                            route = when (place) {
                                Place.CURRENCY -> Route.CURRENCY
                                Place.UNITS -> Route.UNITS
                                Place.TRADES -> Route.PROFESSIONS
                                Place.SETTINGS -> Route.SETTINGS
                            }
                        }
                    }
                    route == Route.CURRENCY -> CurrencyScreen(rates, back)
                    route == Route.UNITS -> UnitsScreen(units, back)
                    route == Route.PROFESSIONS -> ProfessionsScreen({ tool -> route = Route.pro(tool) }, back)
                    route == Route.SETTINGS -> SettingsScreen(state.history.size, state::clearHistory, back)
                    else -> Route.proTool(route)?.let { ProScreen(it, back) } ?: LaunchedEffect(route) { route = Route.CALCULATOR }
                }
            } }
        }
    }

    /** The calculator for the family's shared settings (module `familia`): it ships all six languages and its own letter size. */
    private fun familia() = FamiliaApp(getString(R.string.app_name), BuildConfig.VERSION_NAME, "SiriusMagic/calculadora.mcp",
        getString(R.string.privacy_text), AppLanguages.codes, letterSize = false, mcp = false)
}

/** The calculator's colours, for the shared screens. */
@androidx.compose.runtime.Composable private fun calcColors() = FamiliaColors(CalcColors.Background, CalcColors.Chip, CalcColors.Key, CalcColors.Text,
    CalcColors.Muted, CalcColors.Accent, CalcColors.OnAccent, danger = CalcColors.Error)
