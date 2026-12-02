package com.zirakusa.calculadora.ui.pro

import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.LedColor
import com.zirakusa.calculadora.engine.LedResistor
import com.zirakusa.calculadora.engine.LedResult
import com.zirakusa.calculadora.engine.VoltageDrop
import com.zirakusa.calculadora.engine.Wattage
import com.zirakusa.calculadora.ui.CalcColors

/** What the person picked; the result follows it live. Null [supply] / [led] = «Otro» (typed). */
class LedResistorState {
    var supply by mutableStateOf<Double?>(5.0)
    var customSupply by mutableStateOf("")
    var led by mutableStateOf<LedColor?>(LedColor.RED)
    var customLed by mutableStateOf("")
    var current by mutableStateOf(VoltageDrop.format(LedResistor.DEFAULT_MA, 0))

    val supplyVolts: Double? get() = supply ?: VoltageDrop.parse(customSupply)
    val ledVolts: Double? get() = led?.volts ?: VoltageDrop.parse(customLed)

    val result: Result<LedResult>? get() {
        val s = supplyVolts; val l = ledVolts; val ma = VoltageDrop.parse(current)
        if (s == null || l == null || ma == null) return null
        return try { Result.success(LedResistor.calculate(s, l, ma)) } catch (e: CalcError) { Result.failure(e) }
    }
}

/** Profesiones › Electrónica › Resistencia para LED: R = (V fuente − V LED) ÷ I, the E24 value and the watts. */
@Composable fun LedResistorScreen(state: LedResistorState = remember { LedResistorState() }, onBack: () -> Unit) =
    ProFrame(R.string.pro_led, R.string.pro_electronics, onBack) {
        state.result?.let { ResultCard(it) } ?: ProCard { Text(stringResource(R.string.led_empty), color = CalcColors.Muted) }

        ProSection(R.string.led_supply) {
            ProChipRow {
                LedResistor.SUPPLIES.forEach { v -> ProPick(state.supply == v, "${VoltageDrop.format(v)} V") { state.supply = v } }
                ProPick(state.supply == null, stringResource(R.string.vd_other)) { state.supply = null }
            }
            if (state.supply == null) ProField(state.customSupply, { state.customSupply = it }, R.string.vd_voltage_hint, "V")
        }
        ProSection(R.string.led_voltage) {
            ProGrid(LedColor.entries + listOf(null)) { color, modifier ->
                val label = color?.let { "${stringResource(ledName(it))} · ${VoltageDrop.format(it.volts)} V" } ?: stringResource(R.string.vd_other)
                ProPick(state.led == color, label, modifier) { state.led = color }
            }
            if (state.led == null) ProField(state.customLed, { state.customLed = it }, R.string.led_voltage_hint, "V")
        }
        ProSection(R.string.led_current) { ProField(state.current, { state.current = it }, R.string.led_current_hint, "mA") }
        Text(stringResource(R.string.led_note), color = CalcColors.Muted, fontSize = 12.sp)
    }

fun ledName(color: LedColor) = when (color) {
    LedColor.RED -> R.string.led_red; LedColor.GREEN_YELLOW -> R.string.led_green_yellow; LedColor.WHITE_BLUE -> R.string.led_white_blue
}

@Composable private fun ResultCard(result: Result<LedResult>) = ProCard {
    val r = result.getOrElse { e ->
        val message = when ((e as? CalcError)?.code) { "TOO_BIG" -> R.string.led_too_big; "LED_ABOVE_SUPPLY" -> R.string.led_above; else -> R.string.vd_invalid }
        Text(stringResource(message), color = CalcColors.Error)
        return@ProCard
    }
    Text(stringResource(R.string.led_standard), fontSize = 12.sp, color = CalcColors.Muted)
    Text(LedResistor.formatOhms(r.standard), fontSize = 34.sp, fontWeight = FontWeight.SemiBold, color = CalcColors.Accent)
    Text(stringResource(R.string.led_formula), fontSize = 12.sp, color = CalcColors.Muted)
    HorizontalDivider(color = CalcColors.Operator)
    Row(Modifier.fillMaxWidth()) {
        ProFigure(R.string.led_exact, LedResistor.formatOhms(r.exact), Modifier.weight(1f))
        ProFigure(R.string.led_real_current, "${VoltageDrop.format(r.currentMa, 1)} mA", Modifier.weight(1f))
        ProFigure(R.string.led_power, "${VoltageDrop.format(r.watts, 3)} W", Modifier.weight(1f))
    }
    val rating = when (r.wattage) {
        Wattage.BIGGER -> stringResource(R.string.led_rating_bigger)
        else -> stringResource(R.string.led_rating, r.wattage.label)
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(rating, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.led_rating_hint), fontSize = 12.sp, color = CalcColors.Muted)
    }
}
