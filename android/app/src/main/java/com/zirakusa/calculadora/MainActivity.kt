package com.zirakusa.calculadora

import android.Manifest
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.zirakusa.calculadora.data.SharedValues
import com.zirakusa.calculadora.mcp.Proposals
import com.zirakusa.calculadora.ui.AskDesk
import com.zirakusa.calculadora.ui.AskDialog
import com.zirakusa.calculadora.ui.AskEnd
import com.zirakusa.calculadora.ui.HubTold
import com.zirakusa.familia.hub.HubAsk
import com.zirakusa.familia.hub.HubIpc
import kotlinx.coroutines.launch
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

    /** What Arka asks and only the person does: erase the history. */
    private lateinit var asks: AskDesk
    /** «Ajustes» opens on «Conexión IPC con Gateway Hub» (from its notification). */
    private var openHub by mutableStateOf(false)
    private val askAsks = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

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
        HubIpc.load(this)
        asks = AskDesk(SharedValues(this)) { Proposals.still(it, history.read()) }
        asks.onDecided = { AskNotes.cancel(this, it) }
        asks.onEnd = { if (it != AskEnd.DONE) Toast.makeText(this, if (it == AskEnd.CHANGED) R.string.ask_changed else R.string.ask_gone, Toast.LENGTH_LONG).show() }
        lifecycleScope.launch { snapshotFlow { HubIpc.enabled }.collect { if (it) askNotifications() } }
        if (savedInstanceState == null) handle(intent)
        setContent {
            CalcTheme { FamiliaHost(familia(), calcColors()) {
                // The expression and degrees/radians come back after turning the phone or coming back later.
                val state = remember { CalculatorState(history, memory = memory) }
                // calc_type (from Arka) writes on this screen while it is open.
                DisposableEffect(state) { CalcMcp.screen = state; onDispose { CalcMcp.screen = null } }
                var route by rememberSaveable { mutableStateOf(Route.CALCULATOR) }
                LaunchedEffect(openHub) { if (openHub) route = Route.SETTINGS }
                HubTold()
                AskDialog(asks) { ask, yes -> asks.decide(ask, yes) { Proposals.apply(it, history).also { state.reloadHistory() } } }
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
                    route == Route.SETTINGS -> SettingsScreen(state.history.size, state::clearHistory, openHub, { openHub = false }, back)
                    else -> Route.proTool(route)?.let { ProScreen(it, back) } ?: LaunchedEffect(route) { route = Route.CALCULATOR }
                }
            } }
        }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); handle(intent) }

    override fun onResume() { super.onResume(); HubIpc.refresh() }

    /**
     * Any app can open this screen with whatever it likes in its [intent]. Only two things are read, and both just show
     * something: a request of Arka's by its number, and the page of the connection. An order opened again from the recent
     * apps is an old one.
     */
    private fun handle(intent: Intent?) {
        if (intent == null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        intent.getStringExtra(ASK)?.let { intent.removeExtra(ASK); asks.review(it); return }
        if (HubAsk.opens(intent)) { intent.removeExtra(HubAsk.OPEN); openHub = true }
    }

    /** Arka's question needs notifications (Android 13+): asked once, when the person turns the connection on. */
    private fun askNotifications() {
        val values = SharedValues(this)
        if (Build.VERSION.SDK_INT < 33 || AskNotes.allowed(this) || values.get(ASKED) != null) return
        values.put(ASKED, "1")
        askAsks.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    companion object {
        /** The number of a request of Arka's, from its notification. */
        const val ASK = "ask"
        private const val ASKED = "asked_notifications"
    }

    /** The calculator for the family's shared settings (module `familia`): it ships all six languages and its own letter size. */
    private fun familia() = FamiliaApp(getString(R.string.app_name), BuildConfig.VERSION_NAME, "SiriusMagic/calculadora.mcp",
        getString(R.string.privacy_text), AppLanguages.codes, letterSize = false, mcp = false)
}

/** The calculator's colours, for the shared screens. */
@androidx.compose.runtime.Composable private fun calcColors() = FamiliaColors(CalcColors.Background, CalcColors.Chip, CalcColors.Key, CalcColors.Text,
    CalcColors.Muted, CalcColors.Accent, CalcColors.OnAccent, danger = CalcColors.Error)
