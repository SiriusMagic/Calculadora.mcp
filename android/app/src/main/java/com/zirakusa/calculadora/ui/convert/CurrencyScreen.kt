package com.zirakusa.calculadora.ui.convert

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.data.RatesSource
import com.zirakusa.calculadora.data.recentFirst
import com.zirakusa.calculadora.engine.Rates
import com.zirakusa.calculadora.ui.CalcColors
import com.zirakusa.familia.ui.FamiliaErrorState
import com.zirakusa.familia.ui.FamiliaOfflineBanner
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Currency
import java.util.Date
import java.util.Locale

/**
 * Conversor de divisas: three currencies, rates kept offline, «Actualizar tasa de cambio» and «moneda local» (as chips).
 * Before the first download it converts with the approximate table that ships with the app ([Rates.FACTORY]) and says so.
 * The local currency comes from the phone's language and region (no location). [onBack] null: no header.
 */
@Composable fun CurrencyScreen(source: RatesSource, onBack: (() -> Unit)? = null) {
    val scope = rememberCoroutineScope()
    var rates by remember { mutableStateOf<Rates?>(source.cached() ?: Rates.FACTORY) }
    var recent by remember { mutableStateOf(source.recent) }
    var failed by remember { mutableStateOf(false) }
    val local = remember { runCatching { Currency.getInstance(Locale.getDefault()).currencyCode }.getOrNull() ?: "USD" }
    val state = remember {
        ConverterState(source.chosen.takeIf { it.size == 3 } ?: listOf(local, "USD", "EUR").distinct().let { if (it.size < 3) it + "MXN" else it }, 4,
            convert = { a, f, t -> rates?.convert(a, f, t) })
    }
    LaunchedEffect(rates) { state.convert = { a, f, t -> rates?.convert(a, f, t) } }
    LaunchedEffect(state.codes) { source.chosen = state.codes }
    fun refresh() = scope.launch { source.refresh().onSuccess { rates = it; failed = false }.onFailure { failed = true } }
    LaunchedEffect(Unit) { if (rates == null || rates!!.factory || System.currentTimeMillis() / 1000 - rates!!.updatedAt > 12 * 3600) refresh() }
    val view = RatesView.of(rates != null, failed)
    // No rates on the phone and the download failed: say so, with «Volver» and «Reintentar», instead of rows of «—».
    if (view == RatesView.FAILED) {
        // As a mode (no onBack), «Volver» does what the system Back does there: back to Calcular.
        val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
        val back: () -> Unit = onBack ?: { dispatcher?.onBackPressed(); Unit }
        Column(Modifier.fillMaxSize().background(CalcColors.Background).systemBarsPadding()) {
            FamiliaOfflineBanner()
            FamiliaErrorState(back, title = stringResource(R.string.rates_error_title), message = stringResource(R.string.rates_none),
                icon = Icons.Outlined.CloudOff, onRetry = { failed = false; refresh() })
        }
        return
    }
    val codes = rates?.let { listOf(it.base) + it.rates.keys }?.distinct()?.sorted() ?: listOf("USD", "EUR")
    val footer = when {
        rates == null && failed -> stringResource(R.string.rates_none)
        rates == null -> stringResource(R.string.rates_loading)
        rates!!.factory -> stringResource(R.string.rates_factory, DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(rates!!.updatedAt * 1000))) +
            if (failed) " · " + stringResource(R.string.rates_offline) else ""
        else -> stringResource(R.string.rates_updated, DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            .format(Date(rates!!.updatedAt * 1000))) + if (failed) " · " + stringResource(R.string.rates_offline) else ""
    }
    ConverterScreen(stringResource(R.string.currency), state, codes.map { Choice(it, currencyName(it), flag(it)) }, footer,
        listOf(stringResource(R.string.rates_refresh) to { refresh(); Unit }, stringResource(R.string.rates_local) to { state.pick(0, local) }),
        onBack, loading = view == RatesView.LOADING, recent = recent,
        onPicked = { code -> recent = recentFirst(recent, code); source.recent = recent }, top = { FamiliaOfflineBanner() })
}

/** What the currency screen shows: the rates (saved or new), their first download, or nothing to convert with after it failed. */
enum class RatesView { READY, LOADING, FAILED;
    companion object {
        /** Saved rates always win (the converter works offline with them); without any, how the download is going. */
        fun of(hasRates: Boolean, failed: Boolean) = when { hasRates -> READY; failed -> FAILED; else -> LOADING }
    }
}

private fun currencyName(code: String) = runCatching { Currency.getInstance(code).getDisplayName(Locale.getDefault()) }.getOrDefault(code)

/** 🇺🇸 from «USD» (the first two letters are the country); the euro has its own flag. */
fun flag(code: String): String {
    if (code == "EUR") return "🇪🇺"
    if (code.length != 3 || !code.all { it in 'A'..'Z' } || code.startsWith("X")) return "💱"
    return code.take(2).map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}

