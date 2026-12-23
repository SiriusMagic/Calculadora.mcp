package com.zirakusa.calculadora.mcp

import com.zirakusa.calculadora.AskNotes
import com.zirakusa.calculadora.data.Ask
import android.content.Context
import com.zirakusa.calculadora.BuildConfig
import com.zirakusa.calculadora.data.CableStore
import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.data.PrefsCableStore
import com.zirakusa.calculadora.data.PrefsCalcMemory
import com.zirakusa.calculadora.data.PrefsHistory
import com.zirakusa.calculadora.data.RatesSource
import com.zirakusa.calculadora.engine.CableProfile
import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.CableWeight
import com.zirakusa.calculadora.engine.Rates
import com.zirakusa.calculadora.ui.CalculatorState
import com.zirakusa.familia.hub.HubIpcProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * The calculator's tools for Arka (Gateway Hub), answered inside the app: JSON-RPC over Android IPC, no server, port,
 * relay or token (FAMILIA.md §3, module `familia` › hub). Arka's harness decides who may do what; here every call still
 * goes through [CalcTools] and its engine.
 */
object CalcMcp {
    /** The calculator on screen (set by the activity), so calc_type writes where the user sees it. */
    var screen: CalculatorState? = null
    @Volatile private var data: CalcData? = null

    fun load(context: Context) { if (data == null) data = AppData(context.applicationContext) }

    /** One JSON-RPC request (or a batch); null for notifications only. */
    fun answer(body: String, data: CalcData = this.data ?: error("not loaded")): String? = runBlocking {
        try {
            val text = body.trim()
            if (text.startsWith("[")) {
                val array = JSONArray(text)
                (0 until array.length()).mapNotNull { rpc(array.getJSONObject(it), data) }.takeIf { it.isNotEmpty() }?.let { JSONArray(it).toString() }
            } else rpc(JSONObject(text), data)?.toString()
        } catch (_: JSONException) { rpcError(null, -32700, "Invalid JSON").toString() }
    }

    private suspend fun rpc(message: JSONObject, data: CalcData): JSONObject? {
        val id = message.opt("id")
        if (id == null || id == JSONObject.NULL) return null // a notification: nothing to answer
        val params = message.optJSONObject("params") ?: JSONObject()
        val result = when (val method = message.optString("method")) {
            "initialize" -> JSONObject()
                .put("protocolVersion", params.optString("protocolVersion").takeIf { it in VERSIONS } ?: VERSIONS.first())
                .put("capabilities", JSONObject().put("tools", JSONObject().put("listChanged", false)))
                .put("serverInfo", JSONObject().put("name", "calculadora").put("title", "Calculadora").put("version", BuildConfig.VERSION_NAME))
                .put("instructions", "The user's calculator on their phone. calc_evaluate solves any expression exactly; the other calc_* tools " +
                    "take plain numbers, convert, read the history or solve the trade calculators (voltage drop, LED resistor, cable metres by " +
                    "weight). Erasing the history needs the person's confirmation inside the app (needs_confirmation). Errors carry a code (structuredContent.error.code).")
            "ping" -> JSONObject()
            "tools/list" -> JSONObject().put("tools", JSONArray(CalcTools.all.map {
                JSONObject().put("name", it.name).put("description", it.description).put("inputSchema", it.schema)
                    .put("annotations", JSONObject().put("readOnlyHint", !it.write).put("destructiveHint", false))
            }))
            "tools/call" -> call(params, data)
            else -> return rpcError(id, -32601, "Method not found: $method")
        }
        return JSONObject().put("jsonrpc", "2.0").put("id", id).put("result", result)
    }

    private suspend fun call(params: JSONObject, data: CalcData): JSONObject = try {
        val out = CalcTools.call(params.optString("name"), params.optJSONObject("arguments") ?: JSONObject(), data)
        JSONObject().put("content", JSONArray().put(JSONObject().put("type", "text").put("text", out.toString()))).put("structuredContent", out)
    } catch (failure: ToolFailure) {
        JSONObject().put("isError", true).put("content", JSONArray().put(JSONObject().put("type", "text").put("text", "${failure.code}: ${failure.message}")))
            .put("structuredContent", JSONObject().put("error", JSONObject().put("code", failure.code).put("message", failure.message)))
    }

    private fun rpcError(id: Any?, code: Int, message: String) = JSONObject().put("jsonrpc", "2.0").put("id", id ?: JSONObject.NULL)
        .put("error", JSONObject().put("code", code).put("message", message))

    private val VERSIONS = listOf("2025-06-18", "2025-03-26", "2024-11-05")

    /** The real calculator: its history, the saved exchange rates, the screen and the saved cables. */
    private class AppData(private val context: Context) : CalcData {
        private val history = PrefsHistory(context)
        private val rates = RatesSource(context)
        private val cables: CableStore = PrefsCableStore(context)
        private fun onScreen(block: () -> Unit) = android.os.Handler(context.mainLooper).post(block)
        override fun history(): List<Entry> = history.read()
        override fun ask(ask: Ask) = AskNotes.propose(context, ask)
        override suspend fun rates(fresh: Boolean): Rates? {
            val saved = rates.cached()
            if (fresh && (saved == null || System.currentTimeMillis() / 1000 - saved.updatedAt > 86_400)) rates.refresh().getOrNull()?.let { return it }
            return saved ?: Rates.FACTORY // approximate, and the reply says so
        }
        override fun type(expression: String, equals: Boolean): String? {
            val result = java.util.concurrent.FutureTask { (screen ?: CalculatorState(history, memory = PrefsCalcMemory(context))).typeFromAi(expression, equals) }
            onScreen { result.run() } // the screen's state lives on the main thread
            return try { result.get(5, java.util.concurrent.TimeUnit.SECONDS) }
            catch (e: java.util.concurrent.ExecutionException) { throw e.cause as? CalcError ?: e } // TOO_LONG, DRAFT_ON_SCREEN
        }
        override fun cableProfiles() = cables.profiles()
        override fun saveCableProfile(profile: CableProfile) = cables.saveProfiles(CableWeight.add(cables.profiles(), profile))
        override fun cableHistory() = cables.history()
    }
}

/** Arka's door (signature permission; `familia` checks it is Arka and the switch is on). */
class HubLinkProvider : HubIpcProvider() {
    override fun run(context: Context, request: String): String? { CalcMcp.load(context); return CalcMcp.answer(request) }
}
