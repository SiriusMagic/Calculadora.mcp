package com.zirakusa.calculadora

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.data.HistoryStore
import com.zirakusa.calculadora.ui.CalcTheme
import com.zirakusa.calculadora.ui.CalculatorScreen
import com.zirakusa.calculadora.ui.CalculatorState
import com.zirakusa.calculadora.ui.McpScreen
import com.zirakusa.calculadora.ui.MenuSheet
import com.zirakusa.calculadora.ui.convert.UnitsScreen
import com.zirakusa.calculadora.ui.pro.VoltageDropScreen
import com.zirakusa.calculadora.ui.pro.VoltageDropState
import com.zirakusa.calculadora.mcp.McpMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotsTest {
    @get:Rule val compose = createComposeRule()

    private val store = object : HistoryStore {
        var list = listOf(Entry("720+100", "820", 0), Entry("60×12", "720", 0), Entry("24×2,50", "60", 0))
        override fun read() = list
        override fun write(entries: List<Entry>) { list = entries }
    }

    @Test fun keypadScientificAndHistory() {
        val state = CalculatorState(store)
        var menu = 0
        var shortcut = ""
        compose.setContent { CalcTheme { CalculatorScreen(state, {}, { menu++ }, listOf("Conversor de divisas" to { shortcut = "currency" })) } }
        listOf("1", "2", "×", "3", "+", "4").forEach { compose.onNodeWithText(it).performClick() }
        compose.onNodeWithText("= 40").assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-keypad.png")
        // Only three buttons on top: ☰, history and the floating window.
        compose.onNodeWithContentDescription("Menú").performClick(); assertEquals(1, menu)
        compose.onNodeWithContentDescription("Ventana flotante").assertExists()
        // A long press on Σ shows the shortcuts.
        compose.onNodeWithContentDescription("Científica").performTouchInput { longClick() }
        compose.onNodeWithText("Conversor de divisas").performClick(); assertEquals("currency", shortcut)
        compose.onNodeWithContentDescription("Científica").performClick()
        compose.onNodeWithText("sin").assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-scientific.png")
        compose.onNodeWithContentDescription("Historial").performClick()
        compose.onNodeWithText("720+100").assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-history.png")
    }

    @Test fun unitConverter() {
        compose.setContent { CalcTheme { UnitsScreen {} } }
        compose.onNodeWithText("Longitud").assertExists()
        compose.onNodeWithText("1000").assertExists()           // 1 km = 1000 m
        onView(isRoot()).captureRoboImage("build/screenshots/calc-units.png")
    }

    @Test fun sideMenu() {
        var went = ""
        compose.setContent { CalcTheme { MenuSheet { went = it } } }
        listOf("Herramientas".uppercase(), "Profesiones".uppercase(), "Electricidad", "Modo MCP", "Ajustes", "Conversor de unidades").forEach {
            compose.onNodeWithText(it).assertExists()
        }
        onView(isRoot()).captureRoboImage("build/screenshots/calc-menu.png")
        compose.onNodeWithText("Caída de tensión").performClick()
        assertEquals("pro/voltage_drop", went)
    }

    @Test fun voltageDrop() {
        val state = VoltageDropState()
        compose.setContent { CalcTheme { VoltageDropScreen(state) {} } }
        compose.onNodeWithText("Escribe la potencia y la distancia para ver la caída de tensión.").assertExists()
        state.power = "1500"; state.distance = "30"
        compose.onNodeWithText("ΔV 3,96 %").assertExists()
        compose.onAllNodesWithText("Medio").onFirst().assertExists()
        compose.onNodeWithText("Para quedar en 3 % o menos: 10 AWG · 5,26 mm².").assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-voltage-drop.png")
        compose.onNodeWithText("14 AWG · 2,08 mm²").performClick()
        compose.onNodeWithText("Precaución").assertExists()
        compose.onNodeWithText("Otro").performClick()
        compose.onNodeWithText("Tu voltaje").performTextInput("12")
        compose.onNodeWithText("Riesgo crítico").assertExists()
    }

    @Test fun mcpMode() {
        McpMode.load(org.robolectric.RuntimeEnvironment.getApplication())
        compose.setContent { CalcTheme { McpScreen({}, {}) {} } }
        listOf("Activar MCP", "Permitir MCP local", "Redireccionar a Hub").forEach { compose.onNodeWithText(it).assertExists() }
        onView(isRoot()).captureRoboImage("build/screenshots/calc-mcp.png")
    }
}
