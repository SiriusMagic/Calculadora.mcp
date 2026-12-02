package com.zirakusa.calculadora.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit
import com.zirakusa.calculadora.R

/**
 * A theme, brought from Stone's «Temas y personalización» and made for keys: the background, the number keys, the
 * operator keys and the cards ([number] is the digit keys). [BLACK] is the calculator's own look (the default).
 */
enum class ThemeSpec(val key: String, val label: Int, val background: Color, val number: Color, val operator: Color, val chip: Color) {
    BLACK("black", R.string.theme_black, Color(0xFF000000), Color(0xFF2C2C2C), Color(0xFF5A5A5A), Color(0xFF1E1E1E)),
    DARK("dark", R.string.theme_dark, Color(0xFF0B0B0D), Color(0xFF26262C), Color(0xFF45454F), Color(0xFF1C1C21)),
    GRAY("gray", R.string.theme_gray, Color(0xFF24242A), Color(0xFF3A3A44), Color(0xFF5A5A66), Color(0xFF303038)),
    MIDNIGHT("midnight", R.string.theme_midnight, Color(0xFF070B16), Color(0xFF17223A), Color(0xFF2B3A5C), Color(0xFF111A2E)),
    COFFEE("coffee", R.string.theme_coffee, Color(0xFF1A120C), Color(0xFF33251A), Color(0xFF52402F), Color(0xFF2A1E15)),
    OCEAN("ocean", R.string.theme_ocean, Color(0xFF061417), Color(0xFF132C32), Color(0xFF22484F), Color(0xFF0E2328)),
    FOREST("forest", R.string.theme_forest, Color(0xFF08130C), Color(0xFF17291D), Color(0xFF284432), Color(0xFF122117)),
    WINE("wine", R.string.theme_wine, Color(0xFF16080D), Color(0xFF30141E), Color(0xFF4F2535), Color(0xFF261018)),
    VIOLET("violet", R.string.theme_violet, Color(0xFF0E0A1A), Color(0xFF221A3C), Color(0xFF3A2E5E), Color(0xFF1A1430)),
    SLATE("slate", R.string.theme_slate, Color(0xFF12161C), Color(0xFF242B36), Color(0xFF3B4555), Color(0xFF1D232C));

    companion object { fun from(key: String?) = entries.firstOrNull { it.key == key } ?: BLACK }
}

/** The accent: the «=» key, the chosen chips, the switches. [ORANGE] is the calculator's own (the default). */
enum class Accent(val key: String, val color: Color, val label: Int) {
    ORANGE("orange", Color(0xFFF7931E), R.string.color_orange),
    GOLD("gold", Color(0xFFF5C518), R.string.color_gold),
    BLUE("blue", Color(0xFF4FB3FF), R.string.color_blue),
    TEAL("teal", Color(0xFF3FD0D4), R.string.color_teal),
    GREEN("green", Color(0xFF4CD27A), R.string.color_green),
    RED("red", Color(0xFFFF5C6C), R.string.color_red),
    PINK("pink", Color(0xFFFF7EB6), R.string.color_pink),
    PURPLE("purple", Color(0xFFB388FF), R.string.color_purple),
    COFFEE("coffee", Color(0xFFC89B6D), R.string.color_coffee),
    WHITE("white", Color(0xFFF2F2F5), R.string.color_white),
    /** Any colour the person mixes; the value lives in [CalcLook.customAccent]. */
    CUSTOM("custom", Color.Unspecified, R.string.color_custom);

    companion object { fun from(key: String?) = entries.firstOrNull { it.key == key } ?: ORANGE }
}

/**
 * «Ajustes › Temas y personalización». Snapshot state, so every screen (and the floating window) changes the moment a
 * value does; kept in this phone's preferences, out of backups like the rest of the app.
 */
object CalcLook {
    const val DEFAULT_CUSTOM = 0xFFF7931E
    val FONT_RANGE = .85f..1.2f

    var theme by mutableStateOf(ThemeSpec.BLACK)
    var accent by mutableStateOf(Accent.ORANGE)
    var customAccent by mutableStateOf(Color(DEFAULT_CUSTOM))
    var fontScale by mutableFloatStateOf(1f)
    private var prefs: android.content.SharedPreferences? = null

    /** The accent actually drawn, whichever swatch is chosen. */
    val accentColor: Color get() = if (accent == Accent.CUSTOM) customAccent else accent.color

    fun load(context: Context) {
        val p = context.getSharedPreferences("look", Context.MODE_PRIVATE).also { prefs = it }
        theme = ThemeSpec.from(p.getString("theme", null))
        accent = Accent.from(p.getString("accent", null))
        customAccent = parseHex(p.getString("customAccent", null).orEmpty()) ?: Color(DEFAULT_CUSTOM)
        fontScale = p.getFloat("fontScale", 1f).let { if (it.isNaN()) 1f else it.coerceIn(FONT_RANGE) }
    }

    fun save() = prefs?.edit {
        putString("theme", theme.key); putString("accent", accent.key); putString("customAccent", hex(customAccent))
        putFloat("fontScale", fontScale)
    }

    /** Back to the calculator's own look: black, orange, normal letters. */
    fun reset() { theme = ThemeSpec.BLACK; accent = Accent.ORANGE; customAccent = Color(DEFAULT_CUSTOM); fontScale = 1f; save() }

    /** Text on the accent: black on light colours (as the orange chips always were), white on deep ones. */
    fun onAccent(color: Color = accentColor) = if (color.luminance() < .25f) Color.White else Color.Black

    /** «#RRGGBB» (always opaque). */
    fun hex(color: Color): String = "#%06X".format(color.toArgb() and 0xFFFFFF)

    /** Reads «#RRGGBB» or «RRGGBB»; null when the text is not a colour. */
    fun parseHex(text: String): Color? {
        val digits = text.trim().removePrefix("#")
        if (digits.length != 6 || !digits.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
        return Color(0xFF000000 or digits.toLong(16))
    }
}
