package com.zirakusa.calculadora.ui.pro

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.zirakusa.calculadora.R

/**
 * Menú › Profesiones: technical calculators, grouped by trade, added one at a time. To add one: its pure math in
 * `engine/`, an entry in [ProTool] (inside its [Profession], or a new profession), its screen in [ProScreen], its texts
 * and, if the AI may use it, a `calc_*` tool with its tests in McpTest.
 */
enum class ProTool(val id: String, val title: Int, val hint: Int) {
    VOLTAGE_DROP("voltage_drop", R.string.pro_voltage_drop, R.string.pro_voltage_drop_hint);

    companion object { fun of(id: String?) = entries.firstOrNull { it.id == id } }
}

enum class Profession(val title: Int, val icon: ImageVector, val tools: List<ProTool>) {
    ELECTRICITY(R.string.pro_electricity, Icons.Outlined.ElectricBolt, listOf(ProTool.VOLTAGE_DROP)),
}

@Composable fun ProScreen(tool: ProTool, onBack: () -> Unit) = when (tool) {
    ProTool.VOLTAGE_DROP -> VoltageDropScreen(onBack = onBack)
}
