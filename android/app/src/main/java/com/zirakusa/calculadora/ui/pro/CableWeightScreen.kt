package com.zirakusa.calculadora.ui.pro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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

/**
 * El cable, sin menú desplegable (0.15.0): una fila de tarjetas que se desliza de lado, primero tus cables (marcador) y
 * después el catálogo (libro). Un toque lo elige; la tarjeta elegida queda en el acento.
 */
@Composable private fun CableSelectorCard(s: CableWeightState, onManage: () -> Unit) {
    val source = s.cableSource
    val pm = s.sourcePerMeter

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CalcColors.Chip).padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.cw_cable).uppercase(), Modifier.weight(1f), fontSize = 11.sp, color = CalcColors.Muted, letterSpacing = 0.8.sp)
            TextButton(onClick = onManage, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Icon(Icons.Outlined.Tune, null, Modifier.size(16.dp), tint = CalcColors.Accent)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.cw_manage), color = CalcColors.Accent, fontSize = 12.sp)
            }
        }

        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(s.profiles) { p ->
                CableTile(p.name, "${VoltageDrop.format(p.perMeter, 4)} ${p.unit.symbol}/m", Icons.Outlined.Bookmark,
                    source is CableSource.Saved && source.profile.id == p.id) { s.cableSource = CableSource.Saved(p) }
            }
            items(CableWeight.CATALOG) { cable ->
                CableTile(cable.label, "${VoltageDrop.format(cable.perMeter, 4)} lb/m", Icons.AutoMirrored.Outlined.MenuBook,
                    source is CableSource.Catalog && source.cable == cable) { s.cableSource = CableSource.Catalog(cable) }
            }
        }

        if (pm != null) Text(
            stringResource(R.string.cw_per_meter_info, VoltageDrop.format(pm, 4), s.sourceUnit),
            Modifier.padding(horizontal = 16.dp), color = CalcColors.Muted, fontSize = 13.sp,
        )
    }
}

/** Una tarjeta del carrusel de cables: su marca o nombre, su peso por metro y de dónde viene (tuyo o del catálogo). */
@Composable private fun CableTile(name: String, perMeter: String, kind: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.width(148.dp).clip(shape)
            .background(if (selected) CalcColors.Accent.copy(alpha = .16f) else CalcColors.Background)
            .border(if (selected) 1.5.dp else 0.dp, if (selected) CalcColors.Accent else Color.Transparent, shape)
            .clickable(onClickLabel = name, onClick = onClick).semantics { this.selected = selected }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(kind, null, Modifier.size(16.dp), tint = if (selected) CalcColors.Accent else CalcColors.Muted)
            Spacer(Modifier.weight(1f))
            if (selected) Icon(Icons.Outlined.Check, null, Modifier.size(16.dp), tint = CalcColors.Accent)
        }
        Text(name, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, color = CalcColors.Text)
        Text(perMeter, fontSize = 12.sp, color = CalcColors.Muted, maxLines = 1)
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
