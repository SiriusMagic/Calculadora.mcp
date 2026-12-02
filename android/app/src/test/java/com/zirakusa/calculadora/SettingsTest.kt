package com.zirakusa.calculadora

import androidx.compose.ui.graphics.Color
import com.zirakusa.calculadora.data.Languages
import com.zirakusa.calculadora.data.SettingsSearch
import com.zirakusa.calculadora.ui.Accent
import com.zirakusa.calculadora.ui.CalcLook
import com.zirakusa.calculadora.ui.ThemeSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ajustes: the search bar, the languages and the look brought from Stone. */
class SettingsTest {
    @Test fun searchIgnoresCapitalsAndAccents() {
        assertTrue(SettingsSearch.matches("idióma", "Idioma", "lenguaje"))
        assertTrue(SettingsSearch.matches("  COLOR  ", "Color de acento", ""))
        assertTrue(SettingsSearch.matches("borrar calculos", "Historial", "historial cálculos borrar"))
        assertFalse(SettingsSearch.matches("borrar tema", "Historial", "historial cálculos borrar"))   // every word must be there
        assertTrue(SettingsSearch.matches("", "Tema"))                                                  // nothing typed: all show
        assertEquals("tamano letra", SettingsSearch.normalize("Tamaño LETRA"))
    }

    @Test fun languagesLikeStone() {
        assertEquals(listOf("es", "en", "pt", "fr", "it", "de"), Languages.all.map { it.first })
        assertEquals("Français", Languages.label("fr"))
        assertEquals("pt", Languages.pick("pt", "en"))          // the chosen one wins
        assertEquals("de", Languages.pick(null, "de"))          // else the phone's, when the app has it
        assertEquals("es", Languages.pick(null, "ja"))          // else Spanish
        assertEquals("es", Languages.pick("xx", null))
    }

    @Test fun theDefaultLookIsTheCalculatorsOwn() {
        assertEquals(ThemeSpec.BLACK, ThemeSpec.from(null)); assertEquals(Accent.ORANGE, Accent.from("nothing"))
        assertEquals(Color(0xFF000000), ThemeSpec.BLACK.background)
        assertEquals(Color(0xFFF7931E), Accent.ORANGE.color)
        // Black text on the orange chips (as before), white on a deep custom colour.
        assertEquals(Color.Black, CalcLook.onAccent(Accent.ORANGE.color))
        assertEquals(Color.White, CalcLook.onAccent(Color(0xFF102040)))
        assertEquals("#F7931E", CalcLook.hex(Accent.ORANGE.color))
        assertEquals(Color(0xFF3FD0D4), CalcLook.parseHex("3fd0d4")); assertNull(CalcLook.parseHex("#12345")); assertNull(CalcLook.parseHex("zzzzzz"))
        assertEquals(ThemeSpec.entries.size, ThemeSpec.entries.map { it.key }.toSet().size)
    }
}
