package com.zirakusa.calculadora.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.familia.ui.AccentMixer
import com.zirakusa.familia.ui.ColorPalette
import kotlin.math.roundToInt

/*
 * The calculator's pieces of Ajustes › Temas y personalización (the page itself is the family's `LookPage`): every theme
 * as a tiny calculator, the accents (with Stone's palette and mixer for «Mío», from the family module) and the letter
 * size. Every change shows at once and is saved.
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
                                    Box(Modifier.size(13.dp).clip(RoundedCornerShape(4.dp)).background(color))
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
        // Stone's palette and mixer, from the family module.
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
