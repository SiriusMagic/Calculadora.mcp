package com.zirakusa.calculadora.ui.pro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.data.PrefsCableStore
import com.zirakusa.calculadora.engine.CableWeight
import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.VoltageDrop
import com.zirakusa.calculadora.ui.CalcColors
import com.zirakusa.calculadora.ui.Round

/**
 * Metros de cable por peso. Pantalla principal: selector de cable (catálogo y guardados), conversor peso ⇄ metros,
 * e historial. El «+» flotante abre la hoja para crear cables y administrar los guardados.
 */
@Composable fun CableWeightScreen(state: CableWeightState? = null, onBack: () -> Unit) {
    val context = LocalContext.current
    val s = state ?: remember { CableWeightState(PrefsCableStore(context)) }
    var sheetOpen by remember { mutableStateOf(false) }
    var sheetTab by remember { mutableIntStateOf(0) }   // 0=Nuevo, 1=Mis cables

    Scaffold(
        containerColor = CalcColors.Background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { sheetTab = 0; sheetOpen = true },
                containerColor = CalcColors.Accent,
                contentColor = CalcColors.OnAccent,
                shape = CircleShape,
            ) { Icon(Icons.Outlined.Add, stringResource(R.string.cw_manage)) }
        }
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .background(CalcColors.Background)
                .systemBarsPadding()
                .imePadding()
                .padding(inner)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top bar
            Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Round(Icons.AutoMirrored.Outlined.ArrowBack, R.string.back, onClick = onBack)
                Column(Modifier.padding(start = 16.dp)) {
                    Text(stringResource(R.string.pro_cable_weight), fontSize = 22.sp)
                    Text(stringResource(R.string.pro_electricity), color = CalcColors.Muted, fontSize = 13.sp)
                }
            }

            // Selector compacto
            CableSelectorCard(s, onManage = { sheetTab = 1; sheetOpen = true })
            // Conversor peso ⇄ metros (con la tara)
            ConverterCard(s)
            // Historial
            CableHistory(s)
            // Nota
            Text(stringResource(R.string.cw_note), color = CalcColors.Muted, fontSize = 12.sp)

            Spacer(Modifier.height(72.dp))   // espacio para el FAB
        }
    }

    if (sheetOpen) {
        CableManagementSheet(s, initialTab = sheetTab) { sheetOpen = false }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Selector de cable
// ─────────────────────────────────────────────────────────────────────────────

@Composable private fun CableSelectorCard(s: CableWeightState, onManage: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val source = s.cableSource
    val pm = s.sourcePerMeter

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CalcColors.Chip).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.cw_cable).uppercase(), fontSize = 11.sp, color = CalcColors.Muted, letterSpacing = 0.8.sp)

        // Chip que despliega el menú
        Box {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(CalcColors.Background).clickable { expanded = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    source?.displayName ?: stringResource(R.string.cw_select_cable),
                    Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (source != null) CalcColors.Text else CalcColors.Muted,
                )
                Icon(Icons.Outlined.ExpandMore, null, tint = CalcColors.Accent)
            }

            DropdownMenu(
                expanded = expanded, onDismissRequest = { expanded = false },
                modifier = Modifier.background(CalcColors.Chip),
            ) {
                // Cables guardados
                if (s.profiles.isNotEmpty()) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.cw_my_cables).uppercase(), fontSize = 11.sp, color = CalcColors.Muted, letterSpacing = 0.8.sp) },
                        onClick = {}, enabled = false,
                    )
                    s.profiles.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.name, color = CalcColors.Text) },
                            onClick = { s.cableSource = CableSource.Saved(p); expanded = false },
                            trailingIcon = if (source is CableSource.Saved && source.profile.id == p.id)
                                ({ Icon(Icons.Outlined.Check, null, tint = CalcColors.Accent) }) else null,
                        )
                    }
                    HorizontalDivider(color = CalcColors.Operator.copy(alpha = .4f), modifier = Modifier.padding(vertical = 4.dp))
                }
                // Catálogo integrado
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.cw_catalog_pick).uppercase(), fontSize = 11.sp, color = CalcColors.Muted, letterSpacing = 0.8.sp) },
                    onClick = {}, enabled = false,
                )
                CableWeight.CATALOG.forEach { cable ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(cable.label, color = CalcColors.Text, fontSize = 15.sp)
                                Text("${VoltageDrop.format(cable.perMeter, 4)} lb/m", color = CalcColors.Muted, fontSize = 12.sp)
                            }
                        },
                        onClick = { s.cableSource = CableSource.Catalog(cable); expanded = false },
                        trailingIcon = if (source is CableSource.Catalog && source.cable == cable)
                            ({ Icon(Icons.Outlined.Check, null, tint = CalcColors.Accent) }) else null,
                    )
                }
            }
        }

        // Peso por metro + botón gestionar
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (pm != null) {
                Text(
                    stringResource(R.string.cw_per_meter_info, VoltageDrop.format(pm, 4), s.sourceUnit),
                    Modifier.weight(1f), color = CalcColors.Muted, fontSize = 13.sp,
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            TextButton(onClick = onManage, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Icon(Icons.Outlined.Tune, null, Modifier.size(16.dp), tint = CalcColors.Accent)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.cw_manage), color = CalcColors.Accent, fontSize = 12.sp)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Conversor peso ⇄ metros: dos lados, los dos editables; el otro se calcula al instante
// ─────────────────────────────────────────────────────────────────────────────

@Composable private fun ConverterCard(s: CableWeightState) {
    val unit = s.sourceUnit
    val error = (s.metersResult?.exceptionOrNull() as? CalcError)?.code

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CalcColors.Chip).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Peso a la izquierda, metros a la derecha, separados por una línea
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            ProSection(R.string.cw_weight, Modifier.weight(1f)) {
                ProField(s.weightShown, s::onWeightTyped, R.string.cw_weight_hint, unit)
            }
            VerticalDivider(Modifier.padding(horizontal = 10.dp), color = CalcColors.Operator)
            ProSection(R.string.cw_meters_label, Modifier.weight(1f)) {
                ProField(s.metersShown, s::onMetersTyped, R.string.cw_direct_meters_hint, "m")
            }
        }

        ProSection(R.string.cw_tare) {
            ProField(s.tare, { s.tare = it }, R.string.cw_tare_hint, unit)
        }

        when {
            error == "TARE_ABOVE_WEIGHT" -> Text(stringResource(R.string.cw_tare_exceeds), color = CalcColors.Error, fontSize = 13.sp)
            error == "TOO_BIG" -> Text(stringResource(R.string.cw_too_big), color = CalcColors.Error, fontSize = 13.sp)
            s.netWeight != null && s.tare.isNotBlank() ->
                Text(stringResource(R.string.cw_net_derived, VoltageDrop.format(s.netWeight!!), unit), color = CalcColors.Muted, fontSize = 12.sp)
        }

        SaveHistoryButton(s)
    }
}

@Composable private fun SaveHistoryButton(s: CableWeightState) {
    var saved by remember(s.metersResult, s.cableSource) { mutableStateOf(false) }
    val canSave = s.cableSource is CableSource.Saved && s.metersResult?.isSuccess == true && !saved
    Button(
        onClick = { if (s.saveMeasurementNew() != null) saved = true },
        Modifier.fillMaxWidth(), enabled = canSave,
        colors = ButtonDefaults.buttonColors(containerColor = CalcColors.Accent, contentColor = CalcColors.OnAccent),
    ) {
        Icon(if (saved) Icons.Outlined.Check else Icons.Outlined.Add, null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(if (saved) R.string.cw_saved else R.string.cw_save))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Bottom sheet de gestión de cables
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun CableManagementSheet(s: CableWeightState, initialTab: Int, onDismiss: () -> Unit) {
    var tab by remember { mutableIntStateOf(initialTab) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CalcColors.Chip,
        dragHandle = { BottomSheetDefaults.DragHandle(color = CalcColors.Muted) },
    ) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().imePadding()) {
            // Tabs
            TabRow(selectedTabIndex = tab, containerColor = CalcColors.Chip, contentColor = CalcColors.Accent) {
                Tab(tab == 0, { tab = 0 }) {
                    Text(stringResource(R.string.cw_new), Modifier.padding(vertical = 12.dp),
                        color = if (tab == 0) CalcColors.Accent else CalcColors.Muted)
                }
                Tab(tab == 1, { tab = 1 }) {
                    Text(stringResource(R.string.cw_my_cables), Modifier.padding(vertical = 12.dp),
                        color = if (tab == 1) CalcColors.Accent else CalcColors.Muted)
                }
            }

            Spacer(Modifier.height(12.dp))

            if (tab == 0) {
                // Formulario nuevo cable
                LaunchedEffect(Unit) { if (s.editId == null) s.newProfile() }
                CableForm(s, onDone = onDismiss)
                Spacer(Modifier.height(16.dp))
            } else {
                // Lista de mis cables
                if (s.profiles.isEmpty()) {
                    Text(stringResource(R.string.cw_no_cable), color = CalcColors.Muted, fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 8.dp))
                } else {
                    s.profiles.forEach { p ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(CalcColors.Background).padding(start = 14.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(p.name, fontSize = 15.sp, color = CalcColors.Text)
                                Text("${VoltageDrop.format(p.perMeter, 4)} ${p.unit.symbol}/m", fontSize = 12.sp, color = CalcColors.Muted)
                            }
                            IconButton({ s.edit(p) }) { Icon(Icons.Outlined.Edit, stringResource(R.string.cw_edit), tint = CalcColors.Muted) }
                            IconButton({ s.deleteProfile(p.id) }) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.cw_delete), tint = CalcColors.Muted) }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
                // Si está editando, mostrar el formulario debajo
                if (s.form) {
                    HorizontalDivider(color = CalcColors.Operator, modifier = Modifier.padding(vertical = 8.dp))
                    CableForm(s)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
