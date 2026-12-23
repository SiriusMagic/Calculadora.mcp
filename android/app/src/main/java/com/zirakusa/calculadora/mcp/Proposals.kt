package com.zirakusa.calculadora.mcp

import com.zirakusa.calculadora.data.Ask
import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.data.HistoryStore
import org.json.JSONObject

/** The only thing the AI asks the person for: to erase the calculations there were when it asked. Later ones stay. */
object Proposals {
    const val CLEAR = "calc_history_clear"

    fun clear(history: List<Entry>) = Ask(CLEAR, JSONObject().put("gone", HistoryStore.serialize(history)).toString())

    /** The calculations [ask] would erase, or none when it isn't a request this app knows. */
    fun gone(ask: Ask): List<Entry> = if (ask.kind != CLEAR) emptyList()
        else HistoryStore.parse(runCatching { JSONObject(ask.args).getString("gone") }.getOrNull())

    /** Every one of them is still there, as it was. */
    fun still(ask: Ask, history: List<Entry>) = gone(ask).let { it.isNotEmpty() && history.containsAll(it) }

    /** Erases them and nothing else. */
    fun apply(ask: Ask, store: HistoryStore): Boolean {
        val now = store.read()
        if (!still(ask, now)) return false
        store.write(now - gone(ask).toSet()); return true
    }
}
