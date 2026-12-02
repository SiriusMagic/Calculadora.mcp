package com.zirakusa.calculadora.ui.pro

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.DropLevel
import com.zirakusa.calculadora.engine.DropResult
import com.zirakusa.calculadora.engine.Gauge
import com.zirakusa.calculadora.engine.Phase
import com.zirakusa.calculadora.engine.VoltageDrop
import com.zirakusa.calculadora.ui.CalcColors
import com.zirakusa.calculadora.ui.Round

/** What the person typed; the result follows it live (null while something is missing or out of range). */
class VoltageDropState {
    var power by mutableStateOf("")
    /** One of [VoltageDrop.VOLTAGES], or null for «Otro» ([customVoltage]). */
    var voltage by mutableStateOf<Int?>(120)
    var customVoltage by mutableStateOf("")
    var phase by mutableStateOf(Phase.SINGLE)
    var distance by mutableStateOf("")
    var gauge by mutableStateOf(Gauge.AWG12)

    val volts: Double? get() = voltage?.toDouble() ?: VoltageDrop.parse(customVoltage)

    /** The result, or the error code of the first wrong field (null with nothing typed yet). */
    val result: Result<DropResult>? get() {
        val p = VoltageDrop.parse(power); val v = volts; val d = VoltageDrop.parse(distance)
        if (p == null || v == null || d == null) return null
        return try { Result.success(VoltageDrop.calculate(p, v, d, gauge, phase)) } catch (e: CalcError) { Result.failure(e) }
    }
}

/** The traffic light colours, from safe to critical. */
object DropColors {
    val Safe = Color(0xFF34C759); val Medium = Color(0xFFFFD60A); val Caution = Color(0xFFFF9500); val Critical = Color(0xFFFF453A)
    fun of(level: DropLevel) = when (level) { DropLevel.SAFE -> Safe; DropLevel.MEDIUM -> Medium; DropLevel.CAUTION -> Caution; DropLevel.CRITICAL -> Critical }
}

/** Profesiones › Electricidad › Caída de tensión: power, voltage, distance and gauge in; current, drop and the light out. */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun VoltageDropScreen(state: VoltageDropState = remember { VoltageDropState() }, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(CalcColors.Background).systemBarsPadding().imePadding().padding(16.dp)
        .verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Round(Icons.AutoMirrored.Outlined.ArrowBack, R.string.back, onClick = onBack)
            Column(Modifier.padding(start = 16.dp)) {
                Text(stringResource(R.string.pro_voltage_drop), fontSize = 22.sp)
                Text(stringResource(R.string.pro_electricity), color = CalcColors.Muted, fontSize = 13.sp)
            }
        }
        state.result?.let { ResultCard(it) } ?: Hint()

        Section(R.string.vd_power) { Field(state.power, { state.power = it }, R.string.vd_power_hint, "W") }
        Section(R.string.vd_voltage) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VoltageDrop.VOLTAGES.forEach { v -> Pick(state.voltage == v, "$v V") { state.voltage = v } }
                Pick(state.voltage == null, stringResource(R.string.vd_other)) { state.voltage = null }
            }
            if (state.voltage == null) Field(state.customVoltage, { state.customVoltage = it }, R.string.vd_voltage_hint, "V")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pick(state.phase == Phase.SINGLE, stringResource(R.string.vd_single)) { state.phase = Phase.SINGLE }
                Pick(state.phase == Phase.THREE, stringResource(R.string.vd_three)) { state.phase = Phase.THREE }
            }
        }
        Section(R.string.vd_distance) { Field(state.distance, { state.distance = it }, R.string.vd_distance_hint, "m") }
        Section(R.string.vd_gauge) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Gauge.entries.forEach { g -> Pick(state.gauge == g, gaugeLabel(g)) { state.gauge = g } }
            }
        }
        Text(stringResource(R.string.vd_note), color = CalcColors.Muted, fontSize = 12.sp)
    }
}

@Composable fun gaugeLabel(g: Gauge) = "${g.awg} AWG · ${g.mm2.replace('.', ',')} mm²"

@Composable fun levelName(level: DropLevel) = stringResource(when (level) {
    DropLevel.SAFE -> R.string.vd_safe; DropLevel.MEDIUM -> R.string.vd_medium
    DropLevel.CAUTION -> R.string.vd_caution; DropLevel.CRITICAL -> R.string.vd_critical
})

@Composable private fun Hint() = Card {
    Text(stringResource(R.string.vd_empty), color = CalcColors.Muted)
}

@Composable private fun ResultCard(result: Result<DropResult>) = Card {
    val r = result.getOrElse { e ->
        Text(stringResource(if ((e as? CalcError)?.code == "TOO_BIG") R.string.vd_too_big else R.string.vd_invalid), color = CalcColors.Error)
        return@Card
    }
    val color = DropColors.of(r.level)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Light(r.level)
        Column(Modifier.padding(start = 16.dp).weight(1f)) {
            Text("ΔV ${VoltageDrop.format(r.percent)} %", fontSize = 34.sp, fontWeight = FontWeight.SemiBold, color = color)
            Text(levelName(r.level), fontSize = 17.sp, color = color)
            Text(stringResource(R.string.vd_levels), fontSize = 12.sp, color = CalcColors.Muted)
        }
    }
    HorizontalDivider(color = CalcColors.Operator)
    Row(Modifier.fillMaxWidth()) {
        Figure(R.string.vd_current, "${VoltageDrop.format(r.current)} A", Modifier.weight(1f))
        Figure(R.string.vd_drop, "${VoltageDrop.format(r.drop)} V", Modifier.weight(1f))
        Figure(R.string.vd_at_load, "${VoltageDrop.format(r.atLoad)} V", Modifier.weight(1f))
    }
    val suggestion = when {
        r.level == DropLevel.SAFE -> null
        r.suggested == null -> stringResource(R.string.vd_no_gauge)
        else -> stringResource(R.string.vd_suggest, gaugeLabel(r.suggested))
    }
    suggestion?.let { Text(it, fontSize = 14.sp, color = CalcColors.Text) }
}

/** Four lights in a column, top red to bottom green; only the current one is lit. */
@Composable private fun Light(level: DropLevel) {
    val name = levelName(level)
    Column(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFF0E0E0E)).padding(8.dp)
        .semantics { contentDescription = name }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        DropLevel.entries.reversed().forEach { l ->
            val on = l == level
            Box(Modifier.size(20.dp).clip(CircleShape).background(DropColors.of(l).copy(alpha = if (on) 1f else .18f))
                .then(if (on) Modifier.border(2.dp, Color.White.copy(alpha = .7f), CircleShape) else Modifier))
        }
    }
}

@Composable private fun Figure(label: Int, value: String, modifier: Modifier) = Column(modifier) {
    Text(stringResource(label), fontSize = 12.sp, color = CalcColors.Muted)
    Text(value, fontSize = 18.sp)
}

@Composable private fun Card(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(CalcColors.Chip).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)

@Composable private fun Section(title: Int, content: @Composable ColumnScope.() -> Unit) =
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(title), fontSize = 16.sp, color = CalcColors.Text)
        content()
    }

@Composable private fun Field(value: String, onChange: (String) -> Unit, placeholder: Int, unit: String) =
    OutlinedTextField(value, { onChange(it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(12)) }, Modifier.fillMaxWidth(),
        singleLine = true, placeholder = { Text(stringResource(placeholder)) }, suffix = { Text(unit, color = CalcColors.Muted) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CalcColors.Accent, cursorColor = CalcColors.Accent))

@Composable private fun Pick(on: Boolean, label: String, onClick: () -> Unit) = FilterChip(on, onClick, { Text(label) },
    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CalcColors.Accent, selectedLabelColor = Color.Black))
