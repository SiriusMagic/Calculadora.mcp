package com.zirakusa.calculadora.ui.pro

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.data.NotesOut
import com.zirakusa.calculadora.engine.CableMeasurement
import com.zirakusa.calculadora.engine.VoltageDrop
import com.zirakusa.calculadora.engine.WeightUnit
import com.zirakusa.calculadora.ui.CalcColors
import java.text.DateFormat
import java.util.Date

/** New or edited cable: brand, model/gauge, unit and the weight per metre, typed or from a weighed sample. [onDone] closes its sheet. */
@Composable internal fun CableForm(s: CableWeightState, onDone: () -> Unit = {}) = ProCard {
    ProSection(R.string.cw_brand) { ProText(s.brand, { s.brand = it }, R.string.cw_brand_hint) }
    ProSection(R.string.cw_model) { ProText(s.model, { s.model = it }, R.string.cw_model_hint) }
    ProSection(R.string.cw_unit) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WeightUnit.entries.forEach { u -> ProPick(s.unit == u, u.symbol, Modifier.weight(1f)) { s.unit = u } }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProPick(!s.calibrate, stringResource(R.string.cw_mode_direct), Modifier.weight(1f)) { s.calibrate = false }
        ProPick(s.calibrate, stringResource(R.string.cw_mode_calibrate), Modifier.weight(1f)) { s.calibrate = true }
    }
    if (s.calibrate) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProSection(R.string.cw_sample_meters, Modifier.weight(1f)) { ProField(s.sampleMeters, { s.sampleMeters = it }, R.string.cw_per_meter_hint, "m") }
        ProSection(R.string.cw_sample_weight, Modifier.weight(1f)) { ProField(s.sampleWeight, { s.sampleWeight = it }, R.string.cw_per_meter_hint, s.unit.symbol) }
    } else ProField(s.perMeter, { s.perMeter = it }, R.string.cw_per_meter_hint, "${s.unit.symbol}/m")
    val per = s.formPerMeter
    when {
        per == null -> {}
        per.isFailure -> Text(stringResource(R.string.cw_form_invalid), color = CalcColors.Error, fontSize = 13.sp)
        s.calibrate -> Text(stringResource(R.string.cw_calibrated, "${VoltageDrop.format(per.getOrThrow(), 4)} ${s.unit.symbol}/m"), color = CalcColors.Accent)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ s.form = false; onDone() }, Modifier.weight(1f)) { Text(stringResource(R.string.cw_cancel), color = CalcColors.Text) }
        Button({ if (s.saveProfile()) onDone() }, Modifier.weight(1f), enabled = s.brand.isNotBlank() && per?.isSuccess == true,
            colors = ButtonDefaults.buttonColors(containerColor = CalcColors.Accent, contentColor = CalcColors.OnAccent)) { Text(stringResource(R.string.cw_save_cable)) }
    }
}

/** The saved measurements, newest first, each with «Copiar», «Enviar a Notas» and delete. */
@Composable internal fun CableHistory(s: CableWeightState) = ProSection(R.string.cw_history) {
    val context = LocalContext.current
    if (s.history.isEmpty()) Text(stringResource(R.string.cw_history_empty), color = CalcColors.Muted, fontSize = 13.sp)
    s.history.forEach { m ->
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CalcColors.Chip).padding(start = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${VoltageDrop.format(m.meters)} m · ${m.name}", fontSize = 15.sp, color = CalcColors.Text)
                Text("${date(m)} · ${VoltageDrop.format(m.total)} ${m.unit.symbol}", fontSize = 12.sp, color = CalcColors.Muted)
            }
            IconButton({ NotesOut.copy(context, m.name, noteBody(context, m)); toast(context, R.string.cw_copied) }) {
                Icon(Icons.Outlined.ContentCopy, stringResource(R.string.cw_copy), tint = CalcColors.Muted)
            }
            IconButton({ sendToNotes(context, m) }) { Icon(Icons.AutoMirrored.Outlined.NoteAdd, stringResource(R.string.cw_to_notes), tint = CalcColors.Accent) }
            IconButton({ s.deleteMeasurement(m) }) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.cw_delete), tint = CalcColors.Muted) }
        }
    }
}

private fun date(m: CableMeasurement) = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(m.at))

private fun noteBody(context: Context, m: CableMeasurement) = context.getString(R.string.cw_note_body, m.name, date(m),
    "${VoltageDrop.format(m.total)} ${m.unit.symbol}", "${VoltageDrop.format(m.tare)} ${m.unit.symbol}",
    "${VoltageDrop.format(m.perMeter, 4)} ${m.unit.symbol}/m", "${VoltageDrop.format(m.meters)} m")

/** To Notas through its inbox (same signature); without Notas, Android's share sheet. */
private fun sendToNotes(context: Context, m: CableMeasurement) {
    val title = context.getString(R.string.cw_note_title, m.name)
    if (NotesOut.toNotas(context, title, noteBody(context, m))) toast(context, R.string.cw_sent)
    else NotesOut.share(context, title, noteBody(context, m), context.getString(R.string.cw_share))
}

private fun toast(context: Context, text: Int) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
