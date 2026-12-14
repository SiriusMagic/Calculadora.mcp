package com.zirakusa.calculadora

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.material3.Text
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.data.HistoryStore
import com.zirakusa.calculadora.ui.CalcTheme
import com.zirakusa.calculadora.ui.CalculatorScreen
import com.zirakusa.calculadora.ui.CalculatorState
import com.zirakusa.calculadora.ui.Mode
import com.zirakusa.calculadora.ui.ModesScreen
import com.zirakusa.calculadora.ui.convert.UnitsScreen
import com.zirakusa.calculadora.ui.pro.VoltageDropScreen
import com.zirakusa.calculadora.ui.pro.VoltageDropState
import com.zirakusa.calculadora.ui.pro.LedResistorScreen
import com.zirakusa.calculadora.ui.pro.CableWeightScreen
import com.zirakusa.calculadora.ui.pro.CableWeightState
import com.zirakusa.calculadora.ui.pro.LedResistorState
import com.zirakusa.calculadora.ui.pro.ProTool
import com.zirakusa.calculadora.ui.pro.ProfessionsScreen
import com.zirakusa.calculadora.ui.Accent
import com.zirakusa.calculadora.ui.CalcLook
import com.zirakusa.calculadora.ui.CalcColors
import com.zirakusa.calculadora.data.AppLanguages
import com.zirakusa.familia.Familia
import com.zirakusa.familia.FamiliaApp
import com.zirakusa.familia.FamiliaColors
import com.zirakusa.familia.FamiliaHost
import com.zirakusa.familia.FamiliaSettings
import com.zirakusa.familia.MemoryValues
import com.zirakusa.calculadora.ui.SettingsScreen
import com.zirakusa.calculadora.ui.ThemeSpec
import com.zirakusa.calculadora.engine.Gauge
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
        var floated = 0
        compose.setContent { CalcTheme { CalculatorScreen(state, { floated++ }) } }
        // The tape: the last calculation, small, above the display.
        compose.onNodeWithText("720+100 = 820").assertExists()
        listOf("1", "2", "×", "3", "+", "4").forEach { compose.onNodeWithText(it).performClick() }
        compose.onNodeWithText("= 40").assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-keypad.png")
        // Only two buttons on top (the menu became the mode rail): history and the floating window.
        compose.onNodeWithContentDescription("Ventana flotante").performClick(); assertEquals(1, floated)
        compose.onNodeWithContentDescription("Científica").performClick()
        compose.onNodeWithText("sin").assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-scientific.png")
        compose.onNodeWithContentDescription("Historial").performClick()
        compose.onNodeWithText("720+100").assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-history.png")
    }

    /** An empty history says what will appear there instead of a lone grey line. */
    @Test fun emptyHistory() {
        val empty = object : HistoryStore { override fun read() = emptyList<Entry>(); override fun write(entries: List<Entry>) {} }
        compose.setContent { CalcTheme { CalculatorScreen(CalculatorState(empty), {}) } }
        compose.onNodeWithContentDescription("Historial").performClick()
        compose.onNodeWithText("Aún no hay cálculos").assertExists()
        compose.onNodeWithText("Aquí aparecerán tus cálculos.").assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-history-empty.png")
    }

    /** Sideways it is always scientific: every key fits on the screen, as on the phone's own calculator. */
    @Config(qualifiers = "es-w891dp-h411dp-land-xhdpi")
    @Test fun landscapeIsScientific() {
        val state = CalculatorState(store)
        compose.setContent { CalcTheme { CalculatorScreen(state, {}) } }
        assertEquals(false, state.scientific)
        listOf("sin", "π", "7", "=").forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        listOf("2", "×", "π").forEach { compose.onNodeWithText(it).performClick() }
        compose.waitForIdle()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-landscape.png")
        assertEquals("2×π", state.expression)
        compose.onNodeWithText("= 6,28", substring = true).assertExists()
    }

    @Test fun unitConverter() {
        compose.setContent { CalcTheme { UnitsScreen {} } }
        compose.onNodeWithText("Longitud").assertExists()
        compose.onNodeWithText("1000").assertExists()           // 1 km = 1000 m
        onView(isRoot()).captureRoboImage("build/screenshots/calc-units.png")
    }

    /** The four modes on the rail (no side menu since 0.15.0): a tap or a swipe changes the page; ⚙ opens Ajustes. */
    @Test fun modeRail() {
        var settled = Mode.CALC
        var settings = 0
        val state = CalculatorState(store)
        compose.setContent { CalcTheme { ModesScreen(Mode.CALC, { settled = it }, { settings++ }) { page ->
            if (page == Mode.CALC) CalculatorScreen(state, {}) else Text("página ${page.name}")
        } } }
        listOf("Calcular", "Divisas", "Unidades", "Oficios").forEach { compose.onNodeWithText(it).assertExists() }
        onView(isRoot()).captureRoboImage("build/screenshots/calc-modes.png")
        compose.onNodeWithText("Unidades").performClick()
        compose.waitForIdle()
        assertEquals(Mode.UNITS, settled)
        compose.onNodeWithText("página UNITS").assertExists()
        compose.onNodeWithContentDescription("Ajustes").performClick(); assertEquals(1, settings)
    }

    /** The code of a row opens a sheet from below (no drop-down list): chips for the few units of a category. */
    @Test fun unitPickerSheet() {
        compose.setContent { CalcTheme { UnitsScreen() } }
        compose.onAllNodesWithContentDescription("Elegir").onFirst().performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("Elegir").onFirst().assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-units-picker.png")
    }

    @Test fun professionCards() {
        var tool: ProTool? = null
        compose.setContent { CalcTheme { ProfessionsScreen({ tool = it }) {} } }
        compose.onNodeWithText("Electricidad").assertExists(); compose.onNodeWithText("Electrónica").assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-professions.png")
        compose.onNodeWithText("Resistencia para LED").performClick()
        assertEquals(ProTool.LED_RESISTOR, tool)
    }

    /** The languages brought from Stone: the same screen in German. */
    @Test @Config(qualifiers = "de-w411dp-h891dp-xhdpi") fun professionCardsInGerman() {
        compose.setContent { CalcTheme { ProfessionsScreen({}) {} } }
        listOf("Berufe", "Elektrik", "Elektronik", "Spannungsfall", "LED-Vorwiderstand").forEach { compose.onNodeWithText(it).assertExists() }
        onView(isRoot()).captureRoboImage("build/screenshots/calc-professions-de.png")
    }

    @Test fun ledResistor() {
        val state = LedResistorState()
        compose.setContent { CalcTheme { LedResistorScreen(state) {} } }
        // 5 V, red, 20 mA (the defaults): 160 Ω, ¼ W.
        assertEquals(2, compose.onAllNodesWithText("160 Ω").fetchSemanticsNodes().size)   // exact and standard are the same here
        compose.onNodeWithText("Usa una resistencia de ¼ W").assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-led.png")
        compose.onNodeWithText("12 V").performClick()
        compose.onNodeWithText("Blanco/Azul · 3,2 V").performClick()
        compose.onNodeWithText("430 Ω").assertExists()
        compose.onNodeWithText("Usa una resistencia de ½ W").assertExists()
        // 3,3 V still lights a white LED (5 Ω), but not one of 3,6 V.
        compose.onNodeWithText("3,3 V").performClick()
        compose.onNodeWithText("5 Ω").assertExists()
        state.led = null; state.customLed = "3,6"
        compose.onNodeWithText("El voltaje del LED debe ser menor que el de la fuente.").assertExists()
    }

    @Test fun cableWeight() {
        val store = com.zirakusa.calculadora.data.CableStore.Memory()
        val state = CableWeightState(store) { 1_764_000_000_000 }
        compose.setContent { CalcTheme { CableWeightScreen(state) {} } }
        compose.onNodeWithText("Guardar cable").assertDoesNotExist()          // no form on the entry screen
        // The «+» sheet holds the new-cable form. Quick calibration: 1 m of «Incablable» weighs 1 lb.
        compose.onNodeWithContentDescription(org.robolectric.RuntimeEnvironment.getApplication().getString(R.string.cw_manage)).performClick()
        compose.waitForIdle()                                                 // the sheet opens a new cable first
        state.brand = "Incablable"; state.model = "12 AWG"
        compose.onNodeWithText("Calibración rápida").performClick()
        state.sampleWeight = "1"
        compose.onNodeWithText("Peso por metro: 1 lb/m").assertExists()
        compose.onNodeWithText("Guardar cable").performClick()
        compose.waitForIdle()                                                 // the sheet closes; the screen recomposes
        compose.onNodeWithText("Calibración rápida").assertDoesNotExist()
        state.weight = "8"; state.tare = "0,5"
        compose.waitForIdle()
        compose.onNodeWithText("7,5").assertExists()                           // the metres side, live
        compose.onNodeWithText("Guardar en el historial").performClick()
        compose.onNodeWithText("7,5 m · Incablable · 12 AWG").assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-cable-weight.png")
        assertEquals(1, store.h.size)
    }

    @Test fun settingsSearchAndLook() {
        CalcLook.load(org.robolectric.RuntimeEnvironment.getApplication())
        Familia.use(FamiliaSettings(MemoryValues()))
        var cleared = 0
        val app = FamiliaApp("Calculadora", "0.9.0", "SiriusMagic/calculadora.mcp", "", AppLanguages.codes, letterSize = false)
        compose.setContent { CalcTheme { FamiliaHost(app, FamiliaColors(CalcColors.Background, CalcColors.Chip, CalcColors.Key, CalcColors.Text,
            CalcColors.Muted, CalcColors.Accent, CalcColors.OnAccent)) { SettingsScreen(3, { cleared++ }) {} } } }
        // Stone's settings, shared by the family, plus the calculator's history.
        listOf("Buscar un ajuste…", "Historial", "Temas y personalización", "Pantalla inmersiva", "Idioma", "Conexión IPC con Gateway Hub",
            "Opiniones y sugerencias", "Sobre Calculadora").forEach { compose.onNodeWithText(it).performScrollTo().assertExists() }
        onView(isRoot()).captureRoboImage("build/screenshots/calc-settings.png")
        // The search filters as you type, without minding accents.
        compose.onNodeWithText("Buscar un ajuste…").performTextInput("idióma")
        compose.onNodeWithText("Idioma").assertExists()
        compose.onNodeWithText("Temas y personalización").assertDoesNotExist()
        compose.onNodeWithContentDescription("Limpiar búsqueda").performClick()
        compose.onNodeWithText("Buscar un ajuste…").performTextInput("historial")
        compose.onNodeWithText("3 cálculos guardados en este teléfono.").assertExists()
        compose.onNodeWithText("Borrar historial").performClick()
        compose.onNodeWithText("Borrar todo").performClick(); assertEquals(1, cleared)
        compose.onNodeWithContentDescription("Limpiar búsqueda").performClick()
        compose.onNodeWithText("Buscar un ajuste…").performTextInput("xyz")
        compose.onNodeWithText("Ningún ajuste coincide con «xyz».").assertExists()
        compose.onNodeWithContentDescription("Limpiar búsqueda").performClick()
        // Temas y personalización: a theme and an accent change the look at once; «Restablecer» brings back black and orange.
        compose.onNodeWithText("Temas y personalización").performClick()
        compose.onNodeWithText("Medianoche").performScrollTo().performClick()
        assertEquals(ThemeSpec.MIDNIGHT, CalcLook.theme)
        compose.onNodeWithContentDescription("Azul").performScrollTo().performClick()
        assertEquals(Accent.BLUE, CalcLook.accent)
        compose.waitForIdle()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-settings-look.png")
        compose.onNodeWithContentDescription("Mío").performClick()
        compose.onNodeWithText("Hex").assertExists()
        compose.onNodeWithText("Restablecer personalización").performScrollTo().performClick()
        assertEquals(ThemeSpec.BLACK, CalcLook.theme); assertEquals(Accent.ORANGE, CalcLook.accent)
        // Back to Ajustes, then «Sobre Calculadora».
        compose.onNodeWithContentDescription("Atrás").performScrollTo().performClick()
        compose.onNodeWithText("Sobre Calculadora").performScrollTo().performClick()
        compose.onNodeWithText("Versión 0.9.0").assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-settings-about.png")
    }

    @Test fun voltageDrop() {
        val state = VoltageDropState()
        compose.setContent { CalcTheme { VoltageDropScreen(state) {} } }
        compose.onNodeWithText("Escribe la potencia y la distancia para ver la caída de tensión.").assertExists()
        state.power = "1500"; state.distance = "30"
        compose.onNodeWithText("ΔV 3,96 %").assertExists()
        compose.onAllNodesWithText("Medio").onFirst().assertExists()
        // Above 3 %: the ideal cable inside the result, and «Aplicar» switches to it at once.
        compose.onNodeWithText("Cable ideal (cobre)").assertExists()
        compose.onNodeWithText("Valor seguro: ΔV 2,48 %").assertExists()
        onView(isRoot()).captureRoboImage("build/screenshots/calc-voltage-drop.png")
        compose.onNodeWithText("Aplicar 10 AWG").performClick()
        assertEquals(Gauge.AWG10, state.gauge)
        compose.onNodeWithText("ΔV 2,48 %").assertExists()
        compose.onNodeWithText("Cable ideal (cobre)").assertDoesNotExist()
        // Power factor: off by default; on, a field appears and the legend follows it.
        compose.onNodeWithText("Cobre a 75 °C", substring = true).assertTextContains("factor de potencia 1.", substring = true)
        compose.onNodeWithText("Usar factor de potencia").performScrollTo().performClick()
        assertEquals(true, state.usePowerFactor)
        compose.onNodeWithText("0,85").assertExists()
        compose.onNodeWithText("Cobre a 75 °C", substring = true).assertTextContains("factor de potencia 0,85.", substring = true)
        onView(isRoot()).captureRoboImage("build/screenshots/calc-voltage-drop-pf.png")
        compose.onNodeWithText("Usar factor de potencia").performScrollTo().performClick()
        compose.onNodeWithText("0,85").assertDoesNotExist()
        compose.onNodeWithText("14 AWG · 2,08 mm²").performScrollTo().performClick()
        compose.onNodeWithText("Precaución").assertExists()
        compose.onNodeWithText("Otro").performScrollTo().performClick()
        compose.onNodeWithText("Tu voltaje").performTextInput("12")
        compose.onNodeWithText("Riesgo crítico").assertExists()
    }

    /** «Conexión IPC con Gateway Hub» replaces the old Modo MCP: one switch, no tokens, relay or ports. */
    @Test fun hubConnection() {
        com.zirakusa.familia.hub.HubIpc.load(org.robolectric.RuntimeEnvironment.getApplication())
        com.zirakusa.familia.hub.HubIpc.enable(true)
        val app = FamiliaApp("Calculadora", "0.12.0", "SiriusMagic/calculadora.mcp", "", AppLanguages.codes, letterSize = false)
        compose.setContent { CalcTheme { FamiliaHost(app, FamiliaColors(CalcColors.Background, CalcColors.Chip, CalcColors.Key, CalcColors.Text,
            CalcColors.Muted, CalcColors.Accent, CalcColors.OnAccent)) {
            com.zirakusa.familia.ui.FamiliaPageScreen(com.zirakusa.familia.ui.FamiliaPage.HUB, {}) {}
        } } }
        listOf("Conexión IPC con Gateway Hub", "Firma verificada · Canal IPC autenticado", "Ir al Hub").forEach { compose.onAllNodesWithText(it).onFirst().assertExists() }
        listOf("Activar MCP", "Permitir MCP local", "Redireccionar a Hub").forEach { compose.onNodeWithText(it).assertDoesNotExist() }
        onView(isRoot()).captureRoboImage("build/screenshots/calc-hub.png")
    }
}
