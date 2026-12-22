package com.zirakusa.calculadora.engine

import org.json.JSONObject
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Exchange rates against [base] (1 base = rates[code]) and when the provider updated them (seconds). [factory]: the
 * approximate table that ships with the app ([FACTORY]), used only until the first download works.
 */
data class Rates(val base: String, val rates: Map<String, BigDecimal>, val updatedAt: Long, val factory: Boolean = false) {
    fun has(code: String) = code == base || code in rates

    /** amount in [from] → [to]; null when a currency is unknown. */
    fun convert(amount: BigDecimal, from: String, to: String): BigDecimal? {
        val a = if (from == base) BigDecimal.ONE else rates[from] ?: return null
        val b = if (to == base) BigDecimal.ONE else rates[to] ?: return null
        return amount.multiply(b, MC).divide(a, MC)
    }

    companion object {
        private val MC = MathContext(34, RoundingMode.HALF_EVEN)
        private val CODE = Regex("^[A-Z]{3}$")

        /**
         * Our own rounded reference table (units per US dollar, around 1 June 2025), so the converter works before the
         * first download. It is marked as approximate everywhere it is shown; «Actualizar tasa de cambio» replaces it.
         */
        val FACTORY = Rates("USD", mapOf(
            "EUR" to "0.88", "GBP" to "0.74", "JPY" to "144", "CNY" to "7.2", "CAD" to "1.37", "AUD" to "1.55", "CHF" to "0.82",
            "MXN" to "19.2", "BRL" to "5.65", "ARS" to "1150", "COP" to "4150", "CLP" to "940", "PEN" to "3.6", "UYU" to "41.5",
            "BOB" to "6.9", "PYG" to "7990", "GTQ" to "7.68", "HNL" to "26", "NIO" to "36.7", "CRC" to "505", "DOP" to "59",
            "INR" to "85.5", "KRW" to "1370", "SEK" to "9.6", "NOK" to "10.1", "DKK" to "6.55", "PLN" to "3.75", "TRY" to "39",
            "ZAR" to "18", "HKD" to "7.85", "SGD" to "1.29", "NZD" to "1.67",
        ).mapValues { BigDecimal(it.value) }, FACTORY_DATE, factory = true)
        /** 2025-06-01T00:00:00Z: the date of [FACTORY]. */
        const val FACTORY_DATE = 1_748_736_000L

        /**
         * The reply of ExchangeRate-API's open endpoint ({"result":"success","base_code":"USD","rates":{…}}). Anything
         * else (an error page, odd values) is refused instead of shown as a rate.
         */
        fun parse(json: String): Rates {
            val o = JSONObject(json)
            require(o.optString("result") == "success") { "provider error" }
            val base = o.getString("base_code").also { require(CODE.matches(it)) }
            val list = o.getJSONObject("rates")
            val rates = list.keys().asSequence().filter(CODE::matches).mapNotNull { code ->
                list.optDouble(code).takeIf { it.isFinite() && it > 0 }?.let { code to BigDecimal(it.toString()) }
            }.toMap()
            require(rates.size >= 10) { "too few rates" }
            return Rates(base, rates, o.optLong("time_last_update_unix"))
        }
    }
}
