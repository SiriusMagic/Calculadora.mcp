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
import com.zirakusa.calculadora.data.PrefsHistory
import com.zirakusa.calculadora.data.RatesSource
import com.zirakusa.calculadora.floating.FloatingService
import com.zirakusa.calculadora.mcp.McpMode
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppIcon.load(this)
        enableEdgeToEdge()
        val history = PrefsHistory(this)
        val rates = RatesSource(this)
        McpMode.load(this)
        setContent {
            CalcTheme {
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
                BackHandler(!drawer.isOpen && route != Route.CALCULATOR) { route = Route.CALCULATOR }
                val back = { route = Route.CALCULATOR }
                when (route) {
                    Route.CALCULATOR -> ModalNavigationDrawer({ MenuSheet(go) }, drawerState = drawer) {
                        // Σ long press: the same shortcuts as the menu's, one tap closer.
                        val quick = listOf(stringResource(R.string.currency) to { go(Route.CURRENCY) }, stringResource(R.string.units) to { go(Route.UNITS) },
                            stringResource(R.string.pro_voltage_drop) to { go(Route.pro(ProTool.VOLTAGE_DROP)) }, stringResource(R.string.settings) to { go(Route.SETTINGS) })
                        CalculatorScreen(state,
                            // Like the phone: the calculator becomes a small window and you go back to what you were doing.
                            onFloat = { if (FloatingService.open(this)) moveTaskToBack(true) },
                            onMenu = { scope.launch { drawer.open() } }, quick = quick)
                    }
                    Route.CURRENCY -> CurrencyScreen(rates, back)
                    Route.UNITS -> UnitsScreen(back)
                    Route.MCP -> McpScreen(::copyLink, ::goToHub, back)
                    Route.SETTINGS -> SettingsScreen(back)
                    else -> Route.proTool(route)?.let { ProScreen(it, back) } ?: LaunchedEffect(route) { route = Route.CALCULATOR }
                }
            }
        }
    }
}
