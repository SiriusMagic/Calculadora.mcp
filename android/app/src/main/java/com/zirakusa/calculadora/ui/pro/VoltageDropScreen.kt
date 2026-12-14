package com.zirakusa.calculadora.ui.pro

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import com.zirakusa.familia.ui.FamiliaFieldError

/** What the person typed; the result follows it live (null while something is missing or out of range). */
class VoltageDropState {
    var power by mutableStateOf("")
    /** One of [VoltageDrop.VOLTAGES], or null for «Otro» ([customVoltage]). */
    var voltage by mutableStateOf<Int?>(120)
    var customVoltage by mutableStateOf("")
    var phase by mutableStateOf(Phase.SINGLE)
    var distance by mutableStateOf("")
    var gauge by mutableStateOf(Gauge.AWG12)
    /** «Usar factor de potencia»: off by default (factor 1). */
    var usePowerFactor by mutableStateOf(false); private set
    var powerFactorText by mutableStateOf("")

    val volts: Double? get() = voltage?.toDouble() ?: VoltageDrop.parse(customVoltage)

    /** The factor in use: 1 while the switch is off; null when it is on and not a number from 0,1 to 1. */
    val powerFactor: Double? get() = if (!usePowerFactor) 1.0
        else VoltageDrop.parse(powerFactorText)?.takeIf { it >= VoltageDrop.MIN_POWER_FACTOR && it <= 1.0 }

    /** The factor is typed but not a number from 0,1 to 1: its field turns red with the rule under it. */
    val powerFactorWrong: Boolean get() = usePowerFactor && powerFactorText.isNotBlank() && powerFactor == null

    /** Turning it on the first time offers a usual motor value, so the result does not vanish. */
    fun switchPowerFactor(on: Boolean) { usePowerFactor = on; if (on && powerFactorText.isBlank()) powerFactorText = "0,85" }

    /** The result, or the error of the first wrong field (null with nothing typed yet). */
    val result: Result<DropResult>? get() {
        val p = VoltageDrop.parse(power); val v = volts; val d = VoltageDrop.parse(distance)
        if (p == null || v == null || d == null) return null
        val pf = powerFactor ?: return Result.failure(CalcError("POWER_FACTOR", "power_factor"))
        return try { Result.success(VoltageDrop.calculate(p, v, d, gauge, phase, pf)) } catch (e: CalcError) { Result.failure(e) }
    }
}

/** The traffic light colours, from safe to critical. */
object DropColors {
    val Safe = Color(0xFF34C759); val Medium = Color(0xFFFFD60A); val Caution = Color(0xFFFF9500); val Critical = Color(0xFFFF453A)
    fun of(level: DropLevel) = when (level) { DropLevel.SAFE -> Safe; DropLevel.MEDIUM -> Medium; DropLevel.CAUTION -> Caution; DropLevel.CRITICAL -> Critical }
}

/**
 * Profesiones › Electricidad › Caída de tensión: power, voltage, distance and gauge in; current, drop and the light out.
 * Compact: power and distance side by side, the voltages in one sideways row, the gauges in two columns.
 */
@Composable fun VoltageDropScreen(state: VoltageDropState = remember { VoltageDropState() }, onBack: () -> Unit) =
    ProFrame(R.string.pro_voltage_drop, R.string.pro_electricity, onBack) {
        state.result?.let { ResultCard(it) { g -> state.gauge = g } } ?: ProCard { Text(stringResource(R.string.vd_empty), color = CalcColors.Muted) }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProSection(R.string.vd_power, Modifier.weight(1f)) { ProField(state.power, { state.power = it }, R.string.vd_power_hint, "W") }
            ProSection(R.string.vd_distance, Modifier.weight(1f)) { ProField(state.distance, { state.distance = it }, R.string.vd_distance_hint, "m") }
        }
        ProSection(R.string.vd_voltage) {
            ProChipRow {
                VoltageDrop.VOLTAGES.forEach { v -> ProPick(state.voltage == v, "$v V") { state.voltage = v } }
                ProPick(state.voltage == null, stringResource(R.string.vd_other)) { state.voltage = null }
            }
            if (state.voltage == null) ProField(state.customVoltage, { state.customVoltage = it }, R.string.vd_voltage_hint, "V")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProPick(state.phase == Phase.SINGLE, stringResource(R.string.vd_single), Modifier.weight(1f)) { state.phase = Phase.SINGLE }
                ProPick(state.phase == Phase.THREE, stringResource(R.string.vd_three), Modifier.weight(1f)) { state.phase = Phase.THREE }
            }
        }
        PowerFactor(state)
        ProSection(R.string.vd_gauge) {
            ProGrid(Gauge.entries) { g, modifier -> ProPick(state.gauge == g, gaugeLabel(g), modifier) { state.gauge = g } }
        }
        val pf = if (state.usePowerFactor) state.powerFactor?.let { VoltageDrop.format(it) } ?: "—" else "1"
        Text(stringResource(R.string.vd_note, pf) + if (state.usePowerFactor) " " + stringResource(R.string.vd_note_pf) else "",
            color = CalcColors.Muted, fontSize = 12.sp)
    }

/** «Usar factor de potencia»: a switch, and the field only while it is on. */
@Composable private fun PowerFactor(state: VoltageDropState) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .toggleable(state.usePowerFactor, role = Role.Switch, onValueChange = state::switchPowerFactor).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.vd_power_factor_use), fontSize = 15.sp)
            Text(stringResource(if (state.usePowerFactor) R.string.vd_power_factor_on else R.string.vd_power_factor_off), fontSize = 12.sp, color = CalcColors.Muted)
        }
        Switch(state.usePowerFactor, null, colors = SwitchDefaults.colors(checkedTrackColor = CalcColors.Accent,
            checkedThumbColor = CalcColors.OnAccent))
    }
    if (state.usePowerFactor) {
        ProField(state.powerFactorText, { state.powerFactorText = it }, R.string.vd_power_factor_hint, "fp", isError = state.powerFactorWrong)
        FamiliaFieldError(if (state.powerFactorWrong) stringResource(R.string.vd_pf_invalid) else null)
    }
}

@Composable fun gaugeLabel(g: Gauge) = "${g.awg} AWG · ${g.mm2.replace('.', ',')} mm²"

@Composable fun levelName(level: DropLevel) = stringResource(when (level) {
    DropLevel.SAFE -> R.string.vd_safe; DropLevel.MEDIUM -> R.string.vd_medium
    DropLevel.CAUTION -> R.string.vd_caution; DropLevel.CRITICAL -> R.string.vd_critical
})

@Composable private fun ResultCard(result: Result<DropResult>, onApply: (Gauge) -> Unit) = ProCard {
    val r = result.getOrElse { e ->
        val message = when ((e as? CalcError)?.code) { "TOO_BIG" -> R.string.vd_too_big; "POWER_FACTOR" -> R.string.vd_pf_invalid; else -> R.string.vd_invalid }
        Text(stringResource(message), color = CalcColors.Error)
        return@ProCard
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
        ProFigure(R.string.vd_current, "${VoltageDrop.format(r.current)} A", Modifier.weight(1f))
        ProFigure(R.string.vd_drop, "${VoltageDrop.format(r.drop)} V", Modifier.weight(1f))
        ProFigure(R.string.vd_at_load, "${VoltageDrop.format(r.atLoad)} V", Modifier.weight(1f))
    }
    val better = r.better
    when {
        r.level == DropLevel.SAFE -> Unit
        better != null -> IdealCable(better, r.suggestedPercent ?: 0.0, onApply)
        else -> Text(stringResource(R.string.vd_no_gauge), fontSize = 14.sp, color = CalcColors.Text)
    }
}

/** Above 3 %: the thinnest copper gauge that is safe, and «Aplicar» to switch to it and recalculate at once. */
@Composable private fun IdealCable(gauge: Gauge, percent: Double, onApply: (Gauge) -> Unit) =
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).border(1.dp, CalcColors.Accent.copy(alpha = .6f), RoundedCornerShape(18.dp))
        .background(CalcColors.Accent.copy(alpha = .08f)).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.vd_ideal), fontSize = 12.sp, color = CalcColors.Accent)
            Text(gaugeLabel(gauge), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.vd_ideal_drop, VoltageDrop.format(percent)), fontSize = 12.sp, color = DropColors.Safe)
        }
        Button({ onApply(gauge) }, colors = ButtonDefaults.buttonColors(CalcColors.Accent, CalcColors.OnAccent),
            contentPadding = PaddingValues(horizontal = 14.dp)) { Text(stringResource(R.string.vd_apply, gauge.awg)) }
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
