package com.zirakusa.calculadora.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import kotlin.math.roundToInt

/*
 * Ajustes › Temas y personalización, brought from Stone without the music player's parts (cover shape, background
 * photo, mascot, shortcut): the theme, the accent (with Stone's touch palette and mixer for «Mío») and the letter size.
 * Every change shows at once and is saved.
 */

/** Every theme as a tiny calculator; tap to apply. The calculator's own black first. */
@Composable internal fun ThemeGrid() {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(end = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ThemeSpec.entries.forEach { spec ->
            val selected = spec == CalcLook.theme
            val name = stringResource(spec.label)
            Column(Modifier.width(72.dp).clickable(role = Role.RadioButton, onClickLabel = name) { CalcLook.theme = spec; CalcLook.save() }
                .semantics { this.selected = selected }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(72.dp, 104.dp).clip(RoundedCornerShape(16.dp)).background(spec.background)
                    .border(if (selected) 3.dp else 1.dp, if (selected) CalcColors.Accent else Color.White.copy(alpha = .15f), RoundedCornerShape(16.dp))
                    .padding(8.dp)) {
                    // Three rows of keys, the last one ending in the accent «=».
                    Column(Modifier.align(Alignment.BottomCenter), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(3) { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                repeat(3) { col ->
                                    val color = when { row == 2 && col == 2 -> CalcColors.Accent; col == 2 -> spec.operator; else -> spec.number }
                                    Box(Modifier.size(13.dp).clip(CircleShape).background(color))
                                }
                            }
                        }
                    }
                    if (selected) Icon(Icons.Outlined.Check, null, Modifier.align(Alignment.TopEnd).size(18.dp), tint = CalcColors.Accent)
                }
                Text(name, Modifier.padding(top = 4.dp), fontSize = 12.sp, maxLines = 1, textAlign = TextAlign.Center,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = if (selected) CalcColors.Accent else CalcColors.Text)
            }
        }
    }
}

/** The accents as circles; «Mío» opens Stone's palette and mixer. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun AccentPicker() {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Accent.entries.forEach { accent ->
            val selected = accent == CalcLook.accent
            val fill = if (accent == Accent.CUSTOM) CalcLook.customAccent else accent.color
            val name = stringResource(accent.label)
            Box(Modifier.size(42.dp).clip(CircleShape).background(fill)
                .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else Color.White.copy(alpha = .15f), CircleShape)
                .clickable(role = Role.RadioButton) { CalcLook.accent = accent; CalcLook.save() }
                .semantics { contentDescription = name; this.selected = selected }, contentAlignment = Alignment.Center) {
                if (accent == Accent.CUSTOM && !selected) Box(Modifier.fillMaxSize().background(Brush.sweepGradient(
                    (0..6).map { Color.hsv(it * 60f % 360f, .85f, 1f) })), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Add, null, tint = Color.White, modifier = Modifier.size(20.dp))
                } else if (selected) Icon(Icons.Outlined.Check, null, tint = CalcLook.onAccent(fill))
            }
        }
    }
    Text(stringResource(if (CalcLook.accent == Accent.CUSTOM) R.string.color_custom else CalcLook.accent.label), fontSize = 13.sp, color = CalcColors.Muted)
    if (CalcLook.accent == Accent.CUSTOM) {
        ColorPalette(CalcLook.customAccent) { CalcLook.customAccent = it; CalcLook.save() }
        AccentMixer(CalcLook.customAccent) { CalcLook.customAccent = it; CalcLook.save() }
    }
}

/** Letter size, with a live sample. */
@Composable internal fun FontSizeSlider() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("A", fontSize = 13.sp, color = CalcColors.Muted)
        Slider(CalcLook.fontScale, { CalcLook.fontScale = (it * 20).roundToInt() / 20f }, Modifier.weight(1f).padding(horizontal = 8.dp),
            valueRange = CalcLook.FONT_RANGE, onValueChangeFinished = { CalcLook.save() },
            colors = SliderDefaults.colors(thumbColor = CalcColors.Accent, activeTrackColor = CalcColors.Accent))
        Text("A", fontSize = 20.sp, color = CalcColors.Muted)
    }
    Text("${(CalcLook.fontScale * 100).roundToInt()} % · 12 + 30 = 42", fontSize = 15.sp, color = CalcColors.Text)
}

/** Stone's touch palette: hue left to right, pale at the top and deep at the bottom; a ring marks the current one. */
@Composable private fun ColorPalette(current: Color, onPick: (Color) -> Unit) {
    val hues = (0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) }
    fun colorAt(offset: Offset, size: IntSize): Color {
        val x = (offset.x / size.width).coerceIn(0f, 1f)
        val y = (offset.y / size.height).coerceIn(0f, 1f)
        val saturation = if (y < .5f) .15f + y / .5f * .85f else 1f
        val value = if (y < .5f) 1f else 1f - (y - .5f) / .5f * .75f
        return Color.hsv(x * 359.9f, saturation, value)
    }
    Canvas(Modifier.fillMaxWidth().padding(top = 4.dp).height(130.dp).clip(RoundedCornerShape(16.dp))
        .border(1.dp, Color.White.copy(alpha = .15f), RoundedCornerShape(16.dp))
        .pointerInput(Unit) { detectTapGestures { onPick(colorAt(it, size)) } }
        .pointerInput(Unit) { detectDragGestures { change, _ -> onPick(colorAt(change.position, size)) } }) {
        drawRect(Brush.horizontalGradient(hues))
        drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = .85f), .5f to Color.Transparent, 1f to Color.Black.copy(alpha = .75f)))
        val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(current.toArgb(), it) }
        val y = if (hsv[2] < .999f) .5f + (1f - hsv[2]) / .75f * .5f else ((hsv[1] - .15f) / .85f * .5f).coerceIn(0f, .5f)
        val center = Offset(hsv[0] / 360f * size.width, y.coerceIn(0f, 1f) * size.height)
        drawCircle(Color.White, 11.dp.toPx(), center, style = Stroke(3.dp.toPx()))
        drawCircle(Color.Black.copy(alpha = .5f), 13.dp.toPx(), center, style = Stroke(1.dp.toPx()))
    }
}

/** Stone's mixer: a hex field plus hue, saturation and brightness. */
@Composable private fun AccentMixer(color: Color, onChange: (Color) -> Unit) {
    val hsv = remember(color) { FloatArray(3).also { android.graphics.Color.colorToHSV(color.toArgb(), it) } }
    var hexText by remember(color) { mutableStateOf(CalcLook.hex(color)) }
    var hexError by remember { mutableStateOf(false) }
    fun emit(h: Float = hsv[0], s: Float = hsv[1], v: Float = hsv[2]) = onChange(Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(color))
        OutlinedTextField(hexText, { text ->
            hexText = text.take(7).uppercase()
            val parsed = CalcLook.parseHex(hexText)
            hexError = parsed == null
            if (parsed != null) onChange(parsed)
        }, Modifier.weight(1f), singleLine = true, isError = hexError, label = { Text(stringResource(R.string.custom_hex)) },
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CalcColors.Accent, cursorColor = CalcColors.Accent))
    }
    MixerSlider(R.string.custom_hue, hsv[0], 0f..360f) { emit(h = it) }
    MixerSlider(R.string.custom_saturation, hsv[1], 0f..1f) { emit(s = it) }
    MixerSlider(R.string.custom_brightness, hsv[2], .25f..1f) { emit(v = it) }
    Text(stringResource(R.string.custom_color_hint), color = CalcColors.Muted, fontSize = 12.sp)
}

@Composable private fun MixerSlider(label: Int, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), Modifier.width(88.dp), fontSize = 13.sp, color = CalcColors.Muted)
        Slider(value, onChange, Modifier.weight(1f), valueRange = range,
            colors = SliderDefaults.colors(thumbColor = CalcColors.Accent, activeTrackColor = CalcColors.Accent))
    }
