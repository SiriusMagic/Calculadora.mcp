package com.zirakusa.calculadora.ui.pro

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.data.PrefsCableStore
import com.zirakusa.calculadora.engine.CableWeight
import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.VoltageDrop
import com.zirakusa.calculadora.ui.CalcColors

/** Profesiones › Electricidad › Metros de cable por peso: metres = (weight − tare) ÷ weight per metre of the saved cable. */
@Composable fun CableWeightScreen(state: CableWeightState? = null, onBack: () -> Unit) {
    val context = LocalContext.current
    val s = state ?: remember { CableWeightState(PrefsCableStore(context)) }
    ProFrame(R.string.pro_cable_weight, R.string.pro_electricity, onBack) {
        ResultCard(s)
        ProSection(R.string.cw_cable) {
            ProChipRow {
                s.profiles.forEach { p -> ProPick(s.selectedId == p.id && !s.form, p.name) { s.selectedId = p.id; s.form = false } }
                ProPick(s.form && s.editId == null, "+ " + stringResource(R.string.cw_new)) { s.newProfile() }
            }
            s.selected?.takeIf { !s.form }?.let { p ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${VoltageDrop.format(p.perMeter, 4)} ${p.unit.symbol}/m", Modifier.weight(1f), color = CalcColors.Muted, fontSize = 13.sp)
                    IconButton({ s.edit(p) }) { Icon(Icons.Outlined.Edit, stringResource(R.string.cw_edit), tint = CalcColors.Muted) }
                    IconButton({ s.deleteProfile(p.id) }) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.cw_delete), tint = CalcColors.Muted) }
                }
            }
        }
        if (s.form) CableForm(s)
        val unit = s.selected?.unit?.symbol ?: s.unit.symbol
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProSection(R.string.cw_weight, Modifier.weight(1f)) { ProField(s.weight, { s.weight = it }, R.string.cw_weight_hint, unit) }
            ProSection(R.string.cw_tare, Modifier.weight(1f)) { ProField(s.tare, { s.tare = it }, R.string.cw_tare_hint, unit) }
        }
        CableHistory(s)
        Text(stringResource(R.string.cw_note), color = CalcColors.Muted, fontSize = 12.sp)
        HorizontalDivider(color = CalcColors.Operator, modifier = Modifier.padding(vertical = 8.dp))
        WeightFromMetersSection(s)
    }
}

@Composable private fun WeightFromMetersSection(s: CableWeightState) {
    ProSection(R.string.cw_weight_from_meters) {
        ProSection(R.string.cw_cable) {
            ProChipRow {
                CableWeight.CATALOG_BRANDS.forEach { b -> ProPick(s.weightBrand == b, b) { s.weightBrand = b } }
            }
        }
        ProSection(R.string.cw_gauge) {
            ProChipRow {
                CableWeight.CATALOG_GAUGES.forEach { g -> ProPick(s.weightGauge == g, "N°$g") { s.weightGauge = g } }
            }
        }
        ProSection(R.string.cw_meters_input) {
            ProField(s.weightMeters, { s.weightMeters = it }, R.string.cw_meters_hint, "m")
        }
        val weight = s.weightResult
        if (weight != null) {
            ProCard {
                Text(stringResource(R.string.cw_weight_result), fontSize = 12.sp, color = CalcColors.Muted)
                Text("${VoltageDrop.format(weight)} lb", fontSize = 34.sp, fontWeight = FontWeight.SemiBold, color = CalcColors.Accent)
                Text(stringResource(R.string.cw_weight_formula), fontSize = 12.sp, color = CalcColors.Muted)
                s.weightKnown?.let { c ->
                    HorizontalDivider(color = CalcColors.Operator)
                    Row(Modifier.fillMaxWidth()) {
                        ProFigure(R.string.cw_per_meter_short, "${VoltageDrop.format(c.perMeter, 4)} lb/m", Modifier.weight(1f))
                        ProFigure(R.string.cw_meters_input, "${VoltageDrop.format(VoltageDrop.parse(s.weightMeters) ?: 0.0)} m", Modifier.weight(1f))
                    }
                }
            }
        }
        Text(stringResource(R.string.cw_catalog_note), color = CalcColors.Muted, fontSize = 12.sp)
    }
}

@Composable private fun ResultCard(s: CableWeightState) = ProCard {
    val result = s.result
    if (result == null) {
        Text(stringResource(if (s.profiles.isEmpty()) R.string.cw_no_cable else R.string.cw_empty), color = CalcColors.Muted)
        return@ProCard
    }
    val meters = result.getOrElse { e ->
        val message = when ((e as? CalcError)?.code) { "TARE_ABOVE_WEIGHT" -> R.string.cw_tare_above; "TOO_BIG" -> R.string.cw_too_big; else -> R.string.vd_invalid }
        Text(stringResource(message), color = CalcColors.Error)
        return@ProCard
    }
    val p = s.selected ?: return@ProCard
    Text(stringResource(R.string.cw_meters_label) + " · " + p.name, fontSize = 12.sp, color = CalcColors.Muted)
    Text("${VoltageDrop.format(meters)} m", fontSize = 34.sp, fontWeight = FontWeight.SemiBold, color = CalcColors.Accent)
    Text(stringResource(R.string.cw_formula), fontSize = 12.sp, color = CalcColors.Muted)
    HorizontalDivider(color = CalcColors.Operator)
    Row(Modifier.fillMaxWidth()) {
        val net = meters * p.perMeter
        ProFigure(R.string.cw_net, "${VoltageDrop.format(net)} ${p.unit.symbol}", Modifier.weight(1f))
        ProFigure(R.string.cw_per_meter_short, "${VoltageDrop.format(p.perMeter, 4)} ${p.unit.symbol}", Modifier.weight(1f))
    }
    var saved by remember(meters, p.id) { mutableStateOf(false) }
    Button({ if (s.saveMeasurement() != null) saved = true }, Modifier.fillMaxWidth(), enabled = !saved,
        colors = ButtonDefaults.buttonColors(containerColor = CalcColors.Accent, contentColor = CalcColors.OnAccent)) {
        Icon(if (saved) Icons.Outlined.Check else Icons.Outlined.Add, null)
        Text(stringResource(if (saved) R.string.cw_saved else R.string.cw_save), Modifier.padding(start = 8.dp))
    }
}
