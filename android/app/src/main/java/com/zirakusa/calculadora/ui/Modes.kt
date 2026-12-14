package com.zirakusa.calculadora.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zirakusa.calculadora.R
import com.zirakusa.familia.hub.HubIpc
import kotlinx.coroutines.launch

/**
 * The calculator's four modes, side by side (0.15.0 replaces the ☰ side menu and its folding lists): you swipe between
 * them or tap one on the rail. Each mode keeps its [route], so back and the Profesiones tools return to the right one.
 */
enum class Mode(val route: String, val label: Int) {
    CALC(Route.CALCULATOR, R.string.mode_calc),
    CURRENCY(Route.CURRENCY, R.string.mode_currency),
    UNITS(Route.UNITS, R.string.mode_units),
    TRADES(Route.PROFESSIONS, R.string.mode_trades);

    companion object { fun of(route: String) = entries.firstOrNull { it.route == route } }
}

/**
 * The modes host: the rail on top (with ⚙ Ajustes; a dot on it while the Hub link is on) and the pages below, one per
 * [Mode]. [shown] is the mode to show (back brings it to the calculator); [onMode] tells which one the person settled on.
 * Sideways the rail hides, so the scientific keys keep their room; swiping still changes the mode.
 */
@Composable fun ModesScreen(shown: Mode, onMode: (Mode) -> Unit, onSettings: () -> Unit, page: @Composable (Mode) -> Unit) {
    val pager = rememberPagerState(shown.ordinal) { Mode.entries.size }
    val scope = rememberCoroutineScope()
    LaunchedEffect(shown) { if (pager.currentPage != shown.ordinal) pager.animateScrollToPage(shown.ordinal) }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { onMode(Mode.entries[it]) } }
    val window = LocalWindowInfo.current.containerSize
    Column(Modifier.fillMaxSize().background(CalcColors.Background).systemBarsPadding()) {
        if (window.width <= window.height) Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            ModeRail(pager, { scope.launch { pager.animateScrollToPage(it) } }, Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Box {
                Round(Icons.Outlined.Settings, R.string.settings, onClick = onSettings)
                if (HubIpc.enabled) Box(Modifier.align(Alignment.TopEnd).padding(12.dp).size(8.dp).clip(CircleShape).background(CalcColors.Accent))
            }
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), key = { Mode.entries[it].route }) { page(Mode.entries[it]) }
    }
}

/**
 * A pill with the four modes and a thumb in the accent that follows the finger while you swipe (not a jump at the end):
 * it sits at the pager's live position, page plus the fraction already swiped.
 */
@Composable fun ModeRail(pager: PagerState, onPick: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.height(56.dp).clip(CircleShape).background(CalcColors.Chip).padding(5.dp)) {
        val count = Mode.entries.size
        val slot = maxWidth / count
        val position = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, count - 1f)
        Box(Modifier.offset(x = slot * position).width(slot).fillMaxHeight().clip(CircleShape).background(CalcColors.Accent))
        Row(Modifier.fillMaxSize()) {
            Mode.entries.forEachIndexed { i, mode ->
                val selected = (position + .5f).toInt() == i
                Box(Modifier.weight(1f).fillMaxHeight().clip(CircleShape).clickable(role = Role.Tab) { onPick(i) }
                    .semantics { this.selected = selected }, contentAlignment = Alignment.Center) {
                    Text(stringResource(mode.label), Modifier.padding(horizontal = 4.dp), color = if (selected) CalcColors.OnAccent else CalcColors.Text,
                        fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1,
                        softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
