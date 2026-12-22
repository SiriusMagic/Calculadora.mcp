package com.zirakusa.calculadora.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Rows of keys; [rows] decides the layout. [round]: true for the big keypad, square keys sized by the width with soft
 * corners (the calculator's own «squircle» since 0.15.0); false fills the given height with smaller corners (scientific
 * mode and the floating window, where 8 rows must fit). [labelOf] says what a key shows now (inv, the angle key, the
 * language's decimal separator); [onLongKey] gets a long press (⌫ held clears everything); [lit] keys glow (inv on).
 */
@Composable fun Keypad(rows: List<List<Key>>, onKey: (Key) -> Unit, describe: (Key) -> String, modifier: Modifier = Modifier,
    gap: Int = 12, small: Boolean = false, round: Boolean = true, labelOf: (Key) -> String = { it.label },
    onLongKey: ((Key) -> Unit)? = null, lit: (Key) -> Boolean = { false }) {
    val shape = if (round) RoundedCornerShape(percent = 32) else RoundedCornerShape(14.dp)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap.dp)) {
        rows.forEach { row ->
            Row((if (round) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().weight(1f)), horizontalArrangement = Arrangement.spacedBy(gap.dp)) {
                row.forEach { key ->
                    val size = if (round) Modifier.weight(1f).aspectRatio(1f) else Modifier.weight(1f).fillMaxHeight()
                    RoundKey(key, size, shape, describe(key), if (small) 20.sp else 32.sp, labelOf(key), lit(key),
                        onLongKey?.takeIf { key == Key.BACK }?.let { long -> { long(key) } }) { onKey(key) }
                }
            }
        }
    }
}

/**
 * One key. Digits on the theme's key colour; the four operators glow in the accent (a tinted key with an accent sign);
 * AC, %, ⌫ and √π on the operator grey; «=» full accent. A press sinks the key a little and taps the phone's vibrator;
 * [onLongClick], when given, answers a long press with a stronger pulse.
 */
@Composable fun RoundKey(key: Key, modifier: Modifier, shape: Shape, spoken: String, size: TextUnit, label: String = key.label,
    lit: Boolean = false, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val (background, ink) = when {
        key == Key.EQUALS || lit -> CalcColors.Accent to CalcColors.OnEquals
        key.isOperator -> CalcColors.Accent.copy(alpha = .18f) to CalcColors.Accent
        key in setOf(Key.CLEAR, Key.PERCENT, Key.BACK, Key.SCIENTIFIC) -> CalcColors.Operator to Color.White
        else -> CalcColors.Key to Color.White
    }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .93f else 1f, label = "key")
    val haptic = LocalHapticFeedback.current
    Box(modifier.graphicsLayer { scaleX = scale; scaleY = scale }.clip(shape).background(CalcColors.Key).background(background)
        .combinedClickable(source, LocalIndication.current,
            onLongClick = onLongClick?.let { long -> { haptic.performHapticFeedback(HapticFeedbackType.LongPress); long() } }) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick()
        }
        .semantics { contentDescription = spoken }, contentAlignment = Alignment.Center) {
        when (key) {
            Key.BACK -> Icon(Icons.AutoMirrored.Outlined.Backspace, null, tint = ink)
            Key.SCIENTIFIC -> Icon(Icons.Outlined.Functions, null, tint = ink)
            else -> Text(label, color = ink, fontSize = if (label.length > 2) size * 0.65f else size, maxLines = 1)
        }
    }
}
