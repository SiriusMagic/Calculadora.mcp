package com.zirakusa.calculadora.ui.pro

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.ui.CalcColors

/**
 * Menú › Profesiones: technical calculators, grouped by trade, added one at a time. To add one: its pure math in
 * `engine/`, an entry in [ProTool] (inside its [Profession], or a new profession), its screen in [ProScreen], its texts
 * and, if the AI may use it, a `calc_*` tool with its tests in McpTest.
 */
enum class ProTool(val id: String, val title: Int, val hint: Int) {
    VOLTAGE_DROP("voltage_drop", R.string.pro_voltage_drop, R.string.pro_voltage_drop_hint),
    LED_RESISTOR("led_resistor", R.string.pro_led, R.string.pro_led_hint),
    CABLE_WEIGHT("cable_weight", R.string.pro_cable_weight, R.string.pro_cable_weight_hint);

    companion object { fun of(id: String?) = entries.firstOrNull { it.id == id } }
}

enum class Profession(val title: Int, val icon: ImageVector, val tools: List<ProTool>) {
    ELECTRICITY(R.string.pro_electricity, Icons.Outlined.ElectricBolt, listOf(ProTool.VOLTAGE_DROP, ProTool.CABLE_WEIGHT)),
    ELECTRONICS(R.string.pro_electronics, Icons.Outlined.Memory, listOf(ProTool.LED_RESISTOR)),
}

@Composable fun ProScreen(tool: ProTool, onBack: () -> Unit) = when (tool) {
    ProTool.VOLTAGE_DROP -> VoltageDropScreen(onBack = onBack)
    ProTool.LED_RESISTOR -> LedResistorScreen(onBack = onBack)
    ProTool.CABLE_WEIGHT -> CableWeightScreen(onBack = onBack)
}

/** «Profesiones»: one clean card per trade, side by side, each with its tools. [onBack] null: shown as the Oficios mode. */
@Composable fun ProfessionsScreen(onTool: (ProTool) -> Unit, onBack: (() -> Unit)? = null) =
    ProFrame(R.string.menu_professions, R.string.pro_intro, onBack) {
        ProGrid(Profession.entries) { profession, modifier -> TradeCard(profession, onTool, modifier) }
    }

@Composable private fun TradeCard(profession: Profession, onTool: (ProTool) -> Unit, modifier: Modifier) =
    Column(modifier.fillMaxHeight().padding(bottom = 8.dp).clip(RoundedCornerShape(24.dp)).background(CalcColors.Chip).padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(CalcColors.Accent.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
                Icon(profession.icon, null, tint = CalcColors.Accent)
            }
            Text(stringResource(profession.title), Modifier.padding(start = 10.dp), fontSize = 17.sp, maxLines = 1)
        }
        HorizontalDivider(color = CalcColors.Operator.copy(alpha = .5f))
        profession.tools.forEach { tool ->
            Row(Modifier.fillMaxWidth().clickable { onTool(tool) }.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(tool.title), fontSize = 15.sp, lineHeight = 19.sp)
                    Text(stringResource(tool.hint), fontSize = 12.sp, color = CalcColors.Muted, lineHeight = 15.sp)
                }
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = CalcColors.Muted)
            }
        }
    }
