package com.zirakusa.calculadora.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/**
 * Black with round grey keys and an orange «=», like the phone's own calculator; the theme and the accent come from
 * [CalcLook] (Ajustes › Temas y personalización), so reading them here keeps every screen in step.
 */
object CalcColors {
    val Background: Color get() = CalcLook.theme.background
    val Key: Color get() = CalcLook.theme.number
    val Operator: Color get() = CalcLook.theme.operator
    val Accent: Color get() = CalcLook.accentColor
    /** Text and icons on [Accent] (chips, buttons). */
    val OnAccent: Color get() = CalcLook.onAccent()
    /** The label of the «=» key: white as always, black only on a very light accent. */
    val OnEquals: Color get() = if (CalcLook.accentColor.luminance() > .65f) Color.Black else Color.White
    val Chip: Color get() = CalcLook.theme.chip
    val Text = Color(0xFFF2F2F2)
    val Muted = Color(0xFF9A9A9A)
    val Error = Color(0xFFFF6B6B)
}

@Composable fun CalcTheme(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    MaterialTheme(darkColorScheme(primary = CalcColors.Accent, onPrimary = CalcColors.OnAccent, background = CalcColors.Background,
        surface = CalcColors.Chip, onBackground = CalcColors.Text, onSurface = CalcColors.Text)) {
        // Text is light everywhere, also outside a Surface (the converters, the floating window); the letter size follows Ajustes.
        CompositionLocalProvider(LocalContentColor provides CalcColors.Text,
            LocalDensity provides Density(density.density, density.fontScale * CalcLook.fontScale), content = content)
    }
}
