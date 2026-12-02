package com.zirakusa.calculadora.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.mcp.McpMode
import com.zirakusa.calculadora.ui.pro.Profession
import com.zirakusa.calculadora.ui.pro.ProTool

/** Where the app is. A plain string, so it survives rotation and a new profession's tool needs no new screen enum. */
object Route {
    const val CALCULATOR = "calc"
    const val CURRENCY = "currency"
    const val UNITS = "units"
    const val MCP = "mcp"
    const val SETTINGS = "settings"
    /** Profesiones: the cards by trade. */
    const val PROFESSIONS = "professions"
    private const val PRO = "pro/"
    fun pro(tool: ProTool) = PRO + tool.id
    fun proTool(route: String) = if (route.startsWith(PRO)) ProTool.of(route.removePrefix(PRO)) else null
}

/** The ☰ side menu: tools (currency, units), Profesiones (by trade), Modo MCP and Ajustes. */
@Composable fun MenuSheet(onGo: (String) -> Unit) {
    ModalDrawerSheet(drawerContainerColor = CalcColors.Chip, drawerContentColor = CalcColors.Text) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 16.dp)) {
            Text(stringResource(R.string.app_name), Modifier.padding(start = 16.dp, bottom = 8.dp), fontSize = 22.sp)
            Header(R.string.menu_tools)
            Item(Icons.Outlined.CurrencyExchange, stringResource(R.string.currency)) { onGo(Route.CURRENCY) }
            Item(Icons.Outlined.Straighten, stringResource(R.string.units)) { onGo(Route.UNITS) }
            Header(R.string.menu_professions)
            Item(Icons.Outlined.WorkOutline, stringResource(R.string.pro_all)) { onGo(Route.PROFESSIONS) }
            Profession.entries.forEach { profession ->
                var open by rememberSaveable(profession.name) { mutableStateOf(true) }
                NavigationDrawerItem(label = { Text(stringResource(profession.title)) }, selected = false, onClick = { open = !open },
                    icon = { Icon(profession.icon, null) },
                    badge = { Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = CalcColors.Muted) },
                    colors = itemColors())
                if (open) profession.tools.forEach { tool ->
                    NavigationDrawerItem(label = { Column {
                        Text(stringResource(tool.title))
                        Text(stringResource(tool.hint), fontSize = 12.sp, color = CalcColors.Muted)
                    } }, selected = false, onClick = { onGo(Route.pro(tool)) }, modifier = Modifier.padding(start = 40.dp), colors = itemColors())
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = CalcColors.Operator)
            val on = McpMode.active || McpMode.localMcp
            NavigationDrawerItem(label = { Text(stringResource(R.string.mcp_title)) }, selected = false, onClick = { onGo(Route.MCP) },
                icon = { Icon(Icons.Outlined.Hub, null) },
                badge = { Text(stringResource(if (on) R.string.mcp_active else R.string.menu_off), color = if (on) CalcColors.Accent else CalcColors.Muted, fontSize = 12.sp) },
                colors = itemColors())
            Item(Icons.Outlined.Settings, stringResource(R.string.settings)) { onGo(Route.SETTINGS) }
        }
    }
}

@Composable private fun Header(text: Int) =
    Text(stringResource(text).uppercase(), Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp), color = CalcColors.Accent, fontSize = 12.sp)

@Composable private fun Item(icon: ImageVector, label: String, onClick: () -> Unit) =
    NavigationDrawerItem(label = { Text(label) }, selected = false, onClick = onClick, icon = { Icon(icon, null) }, colors = itemColors())

@Composable private fun itemColors() = NavigationDrawerItemDefaults.colors(unselectedContainerColor = Color.Transparent,
    unselectedTextColor = CalcColors.Text, unselectedIconColor = CalcColors.Text)
