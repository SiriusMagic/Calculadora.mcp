package com.zirakusa.calculadora

import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.engine.CableMeasurement
import com.zirakusa.calculadora.engine.CableProfile
import com.zirakusa.calculadora.engine.CableWeight
import com.zirakusa.calculadora.engine.WeightUnit
import com.zirakusa.calculadora.engine.Rates
import com.zirakusa.calculadora.mcp.Access
import com.zirakusa.calculadora.mcp.CalcData
import com.zirakusa.calculadora.mcp.HubLink
import com.zirakusa.calculadora.mcp.Kind
import com.zirakusa.calculadora.mcp.McpHandler
import com.zirakusa.calculadora.mcp.McpMode
import com.zirakusa.calculadora.mcp.Token
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

/** The calculator's MCP: tools list, good calls, bad arguments, not found, read-only, and the hub link. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class McpTest {
    private val data = object : CalcData {
        var history = listOf(Entry("720+100", "820", 0), Entry("60×12", "720", 0))
        var typed: Pair<String, Boolean>? = null
        override fun history() = history
        override fun clearHistory() { history = emptyList() }
        override suspend fun rates(fresh: Boolean) = Rates("USD", mapOf("EUR" to BigDecimal("0.9"), "MXN" to BigDecimal("18")), 1_763_596_800)
        override fun type(expression: String, equals: Boolean): String? { typed = expression to equals; return if (equals) "42" else null }
        var cables = listOf(CableProfile("a", "Incablable", "12 AWG", 1.0, WeightUnit.LB), CableProfile("b", "Cobrex", "", 0.05, WeightUnit.KG))
        override fun cableProfiles() = cables
        override fun saveCableProfile(profile: CableProfile) { cables = CableWeight.upsert(cables, profile) }
        override fun cableHistory() = listOf(CableMeasurement(0, "Incablable", "12 AWG", 8.0, 0.5, WeightUnit.LB, 1.0, 7.5))
    }
    private val reader = Token("r", "Claude", "cal_" + "r".repeat(40), Access.READ, Kind.HUB, "Cuentas")
    private val writer = Token("w", "ChatGPT", "cal_" + "w".repeat(40), Access.WRITE)
    private val paused = Token("p", "Pausado", "cal_" + "p".repeat(40), Access.WRITE, paused = true)
    private val expired = Token("e", "Viejo", "cal_" + "e".repeat(40), Access.WRITE, expiresAt = 1)
    private val handler = McpHandler({ listOf(reader, writer, paused, expired) }, data, "0.3.0")

    private fun rpc(token: Token, method: String, params: JSONObject = JSONObject()) = runBlocking {
        JSONObject(handler.handle("POST", "/mcp", mapOf("Authorization" to "Bearer ${token.secret}"), emptyMap(),
            JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", method).put("params", params).toString()).body).getJSONObject("result")
    }
    private fun tool(token: Token, name: String, args: JSONObject) = rpc(token, "tools/call", JSONObject().put("name", name).put("arguments", args))
    private fun ok(token: Token, name: String, args: JSONObject) = tool(token, name, args).also { assertFalse(it.toString(), it.optBoolean("isError")) }.getJSONObject("structuredContent")
    private fun code(token: Token, name: String, args: JSONObject) = tool(token, name, args).also { assertTrue(it.optBoolean("isError")) }
        .getJSONObject("structuredContent").getJSONObject("error").getString("code")

    @Test fun toolsFollowTheAccess() {
        val read = rpc(reader, "tools/list").getJSONArray("tools").toString()
        assertTrue(read.contains("calc_multiply")); assertTrue(read.contains("calc_convert_currency")); assertFalse(read.contains("calc_type"))
        assertTrue(rpc(writer, "tools/list").getJSONArray("tools").toString().contains("calc_history_clear"))
        assertEquals("hub", rpc(reader, "initialize").getJSONObject("_meta").getJSONObject(McpHandler.TOKEN_META).getString("kind"))
    }

    @Test fun pausedAndExpiredTokensAreRefused() {
        listOf(paused, expired).forEach { t ->
            val reply = runBlocking { handler.handle("POST", "/mcp", mapOf("Authorization" to "Bearer ${t.secret}"), emptyMap(), "{}") }
            assertEquals(401, reply.status)
        }
        val unknown = runBlocking { handler.handle("POST", "/mcp", emptyMap(), mapOf("token" to "cal_nope"), "{}") }
        assertEquals(401, unknown.status)
    }

    /** Profesiones › Electricidad › Caída de tensión, for the AI: list, good call, bad arguments and «not found». */
    @Test fun voltageDropTool() {
        assertTrue(rpc(reader, "tools/list").getJSONArray("tools").toString().contains("calc_voltage_drop"))
        val r = ok(reader, "calc_voltage_drop", JSONObject().put("power_w", 1500).put("voltage_v", 120).put("distance_m", "30").put("gauge_awg", 12))
        assertEquals("12.5", r.getString("current_a")); assertEquals("4.75", r.getString("drop_v"))
        assertEquals("115.25", r.getString("voltage_at_load_v")); assertEquals("3.96", r.getString("drop_percent"))
        assertEquals("medium", r.getString("level")); assertEquals(10, r.getInt("suggested_awg"))
        assertEquals("single", r.getString("phase"))
        val tri = ok(reader, "calc_voltage_drop", JSONObject().put("power_w", 10000).put("voltage_v", 220).put("distance_m", 50).put("gauge_awg", 8).put("phase", "three"))
        assertEquals("safe", tri.getString("level"))
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_voltage_drop", JSONObject().put("power_w", "mucho").put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 12)))
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_voltage_drop", JSONObject().put("power_w", 0).put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 12)))
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_voltage_drop", JSONObject().put("power_w", 100).put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 12).put("phase", "dos")))
        assertEquals("TOO_BIG", code(reader, "calc_voltage_drop", JSONObject().put("power_w", 100).put("voltage_v", 120).put("distance_m", 99999).put("gauge_awg", 12)))
        assertEquals("UNKNOWN_GAUGE", code(reader, "calc_voltage_drop", JSONObject().put("power_w", 100).put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 13)))
        // Optional power factor: off (1) unless given.
        assertEquals("1", r.getString("power_factor"))
        val pf = ok(reader, "calc_voltage_drop", JSONObject().put("power_w", 1500).put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 12).put("power_factor", "0.85"))
        assertEquals("14.71", pf.getString("current_a")); assertEquals("4.65", pf.getString("drop_percent")); assertEquals("0.85", pf.getString("power_factor"))
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_voltage_drop", JSONObject().put("power_w", 1500).put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 12).put("power_factor", 1.5)))
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_voltage_drop", JSONObject().put("power_w", 1500).put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 12).put("power_factor", "alto")))
    }

    @Test fun ledResistorTool() {
        assertTrue(rpc(reader, "tools/list").getJSONArray("tools").toString().contains("calc_led_resistor"))
        val red = ok(reader, "calc_led_resistor", JSONObject().put("supply_v", 5).put("led_color", "red"))
        assertEquals("160", red.getString("exact_ohms")); assertEquals("160 Ω", red.getString("standard"))
        assertEquals("20", red.getString("current_ma")); assertEquals("1/4", red.getString("rating_w")); assertEquals("1.8", red.getString("led_v"))
        val white = ok(reader, "calc_led_resistor", JSONObject().put("supply_v", "12").put("led_v", 3.2).put("current_ma", 20))
        assertEquals("430", white.getString("standard_ohms")); assertEquals("1/2", white.getString("rating_w"))
        // Bad arguments: no LED voltage, a word, an LED above the supply, too much current.
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_led_resistor", JSONObject().put("supply_v", 5)))
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_led_resistor", JSONObject().put("supply_v", "cinco").put("led_color", "red")))
        assertEquals("LED_ABOVE_SUPPLY", code(reader, "calc_led_resistor", JSONObject().put("supply_v", 3).put("led_color", "white")))
        assertEquals("TOO_BIG", code(reader, "calc_led_resistor", JSONObject().put("supply_v", 5).put("led_color", "red").put("current_ma", 9999)))
        // Not found: a colour without a preset.
        assertEquals("UNKNOWN_COLOR", code(reader, "calc_led_resistor", JSONObject().put("supply_v", 5).put("led_color", "ultravioleta")))
    }

    @Test fun operationsAreExactAndGoThroughTheEngine() {
        assertEquals("0.3", ok(reader, "calc_add", JSONObject().put("numbers", JSONArray(listOf("0.1", 0.2)))).getString("result"))
        assertEquals("-7", ok(reader, "calc_subtract", JSONObject().put("a", 3).put("b", 10)).getString("result"))
        assertEquals("150", ok(reader, "calc_multiply", JSONObject().put("numbers", JSONArray(listOf(2, 3, 25)))).getString("result"))
        assertEquals("0.333333333333", ok(reader, "calc_divide", JSONObject().put("a", 1).put("b", 3)).getString("result"))
        assertEquals("30", ok(reader, "calc_percent", JSONObject().put("percent", 15).put("of", 200)).getString("result"))
        assertEquals("1024", ok(reader, "calc_power", JSONObject().put("base", 2).put("exponent", 10)).getString("result"))
        assertEquals("110", ok(reader, "calc_evaluate", JSONObject().put("expression", "100+10%")).getString("result"))
        assertEquals("1", ok(reader, "calc_evaluate", JSONObject().put("expression", "2×sin(30)")).getString("result"))
    }

    @Test fun badInputIsAnErrorCodeNeverCode() {
        assertEquals("DIVISION_BY_ZERO", code(reader, "calc_divide", JSONObject().put("a", 1).put("b", 0)))
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_add", JSONObject().put("numbers", JSONArray(listOf("1", "2);x")))))
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_add", JSONObject().put("numbers", JSONArray(listOf(1)))))
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_subtract", JSONObject().put("a", "uno").put("b", 1)))
        assertEquals("DOMAIN", code(reader, "calc_sqrt", JSONObject().put("x", -4)))
        assertEquals("SYNTAX", code(reader, "calc_evaluate", JSONObject().put("expression", "Runtime.exec()")))
        assertEquals("UNKNOWN_TOOL", code(reader, "calc_hack", JSONObject()))
    }

    @Test fun historyCurrenciesAndUnits() {
        assertEquals(1, ok(reader, "calc_history", JSONObject().put("query", "720+")).getInt("total"))
        assertEquals("90", ok(reader, "calc_convert_currency", JSONObject().put("amount", 100).put("from", "usd").put("to", "EUR")).getString("result"))
        assertEquals("UNKNOWN_CURRENCY", code(reader, "calc_convert_currency", JSONObject().put("amount", 1).put("from", "USD").put("to", "ZZZ")))
        assertEquals("1.609344", ok(reader, "calc_convert_units", JSONObject().put("value", 1).put("category", "length").put("from", "mi").put("to", "km")).getString("result"))
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_convert_units", JSONObject().put("value", 1).put("category", "LENGTH").put("from", "mi").put("to", "kg")))
        assertTrue(ok(reader, "calc_units", JSONObject()).has("TEMPERATURE"))
    }

    @Test fun typingAndClearingNeedAWriteToken() {
        assertEquals("READ_ONLY", code(reader, "calc_type", JSONObject().put("expression", "6*7")))
        assertEquals("42", ok(writer, "calc_type", JSONObject().put("expression", "6*7").put("equals", true)).getString("result"))
        assertEquals("6*7" to true, data.typed)
        assertEquals("INVALID_ARGUMENT", code(writer, "calc_type", JSONObject().put("expression", "<script>")))
        ok(writer, "calc_history_clear", JSONObject())
        assertTrue(data.history.isEmpty())
    }

    @Test fun arkaTurnsTheRedirectOnAndOff() {
        McpMode.load(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        McpMode.redirect(false)
        assertEquals("REDIRECT_OFF", HubLink.answer(true).getString("error"))
        // Only the same developer (Arka) may connect, disconnect, read the status or run a tool.
        listOf(HubLink.connect(false), HubLink.disconnect(false), HubLink.status(false), HubLink.tool(false, "{}"))
            .forEach { assertEquals("NOT_SAME_DEVELOPER", it.getString("error")) }
        assertTrue(HubLink.connect(true).getString("link")!!.contains("/mcp?token=cal_"))
        assertTrue(McpMode.hubRedirect)                                   // Arka's «Activar MCP» is «Redireccionar a Hub»
        assertTrue(HubLink.status(true).getBoolean("remote"))
        // While redirecting only the hub's token is served; the user's tokens wait.
        val mine = McpMode.create("Claude", Access.READ, Kind.LLM, "", 0)
        assertEquals(listOf(Kind.REDIRECT), McpMode.served().map { it.kind })
        assertFalse(HubLink.disconnect(true).getBoolean("remote"))
        assertEquals(listOf(mine.secret), McpMode.served().map { it.secret })
        McpMode.revoke(mine.id)
        assertTrue(McpMode.served().isEmpty())
        assertEquals("REDIRECT_OFF", HubLink.answer(true).getString("error"))
    }

    @Test fun userTokensArePausedAndRevoked() {
        McpMode.load(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        val t = McpMode.create("  ", Access.WRITE, Kind.HUB, "x".repeat(500), 30)
        assertTrue(t.name.startsWith("Agente")); assertEquals(Token.USAGE_MAX, t.usage.length); assertTrue(t.expiresAt > 0)
        assertTrue(t.secret.startsWith("cal_")); assertTrue(McpMode.linkFor(t.secret).endsWith("/mcp?token=${t.secret}"))
        McpMode.setPaused(t.id, true)
        assertTrue(McpMode.tokens.first { it.id == t.id }.paused)
        // Saved and read back: the list never holds the hub's own token.
        assertEquals(listOf(t.id), Token.parse(Token.serialize(McpMode.tokens + Token("z", "Hub", "cal_" + "z".repeat(40), Access.WRITE, Kind.REDIRECT))).map { it.id })
        McpMode.revoke(t.id)
        assertTrue(McpMode.tokens.none { it.id == t.id })
    }

    @Test fun theOldHubTokenIsKept() {
        val old = """[{"id":"a","secret":"cal_${"l".repeat(40)}","kind":"llm"},{"id":"b","secret":"cal_${"h".repeat(40)}","kind":"redirect"}]"""
        assertEquals("cal_" + "h".repeat(40), com.zirakusa.calculadora.mcp.Legacy.redirectSecret(old))
        assertEquals(null, com.zirakusa.calculadora.mcp.Legacy.redirectSecret("[]"))
        assertEquals(null, com.zirakusa.calculadora.mcp.Legacy.redirectSecret(""))
    }

    /** Lucía runs a tool on the phone through the same handler, only with «Permitir MCP local» (or the redirect) on. */
    @Test fun luciaRunsToolsOnThePhone() {
        val relay = McpMode.relayUrl
        McpMode.relayUrl = ""                                             // no relay in tests
        McpMode.load(org.robolectric.RuntimeEnvironment.getApplication())
        McpMode.redirect(false); McpMode.allowLocal(false)
        assertEquals(null, McpMode.local("{}"))
        assertEquals("LOCAL_MCP_OFF", HubLink.tool(true, "{}").getString("error"))
        McpMode.allowLocal(true)
        assertTrue(HubLink.status(true).getBoolean("localMcp"))
        val list = JSONObject(McpMode.local("""{"jsonrpc":"2.0","id":1,"method":"tools/list"}""")!!)
        assertTrue(list.getJSONObject("result").getJSONArray("tools").length() > 0)
        val viaProvider = JSONObject(HubLink.tool(true, """{"jsonrpc":"2.0","id":2,"method":"tools/list"}""").getString("response"))
        assertEquals(2, viaProvider.getInt("id"))
        assertEquals("BAD_REQUEST", HubLink.tool(true, "").getString("error"))
        // With «Redireccionar a Hub» on, Lucía may too.
        McpMode.allowLocal(false); McpMode.redirect(true)
        assertTrue(McpMode.local("""{"jsonrpc":"2.0","id":3,"method":"ping"}""") != null)
        McpMode.redirect(false)
        McpMode.relayUrl = relay                                          // as the other tests expect
    }

    /** Profesiones › Electricidad › Metros de cable por peso: list, good calls, bad arguments, «not found» and read-only. */
    @Test fun cableWeightTools() {
        val list = rpc(reader, "tools/list").getJSONArray("tools").toString()
        assertTrue(list.contains("calc_cable_meters")); assertTrue(list.contains("calc_cable_profiles")); assertTrue(list.contains("calc_cable_history"))
        assertFalse(list.contains("calc_cable_profile_save"))
        // 8 lb of «Incablable» (1 lb/m) on a 0,5 lb spool: 7,5 m.
        val r = ok(reader, "calc_cable_meters", JSONObject().put("brand", "incablable").put("weight", 8).put("tare", "0.5"))
        assertEquals("7.5", r.getString("meters")); assertEquals("lb", r.getString("unit")); assertEquals("12 AWG", r.getJSONObject("cable").getString("model"))
        // Weight given in kg for a cable saved in kg; and a cable saved in kg weighed in lb (converted).
        assertEquals("20", ok(reader, "calc_cable_meters", JSONObject().put("brand", "Cobrex").put("weight", 1)).getString("meters"))
        assertEquals("9.07", ok(reader, "calc_cable_meters", JSONObject().put("brand", "Cobrex").put("weight", 1).put("unit", "lb")).getString("meters"))
        assertEquals("40", ok(reader, "calc_cable_meters", JSONObject().put("per_meter", 0.25).put("weight", 10)).getString("meters"))
        assertEquals(2, ok(reader, "calc_cable_profiles", JSONObject()).getJSONArray("cables").length())
        assertEquals("7.5", ok(reader, "calc_cable_history", JSONObject().put("query", "incab")).getJSONArray("measurements").getJSONObject(0).getString("meters"))
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_cable_meters", JSONObject().put("weight", 8)))
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_cable_meters", JSONObject().put("brand", "Incablable").put("weight", "ocho")))
        assertEquals("INVALID_ARGUMENT", code(reader, "calc_cable_meters", JSONObject().put("brand", "Incablable").put("weight", 8).put("unit", "oz")))
        assertEquals("TARE_ABOVE_WEIGHT", code(reader, "calc_cable_meters", JSONObject().put("brand", "Incablable").put("weight", 8).put("tare", 9)))
        assertEquals("UNKNOWN_CABLE", code(reader, "calc_cable_meters", JSONObject().put("brand", "Nadie").put("weight", 8)))
        assertEquals("UNKNOWN_CABLE", code(reader, "calc_cable_meters", JSONObject().put("brand", "Incablable").put("model", "6 AWG").put("weight", 8)))
        // Saving needs a read-and-write token; calibration: 3 m weigh 1.5 lb → 0.5 lb/m.
        assertEquals("READ_ONLY", code(reader, "calc_cable_profile_save", JSONObject().put("brand", "Nueva").put("per_meter", 1)))
        val saved = ok(writer, "calc_cable_profile_save", JSONObject().put("brand", "Nueva").put("model", "14").put("sample_m", 3).put("sample_weight", 1.5))
        assertEquals("0.5", saved.getJSONObject("cable").getString("per_meter"))
        assertEquals("16", ok(reader, "calc_cable_meters", JSONObject().put("brand", "Nueva").put("weight", 8)).getString("meters"))
        ok(writer, "calc_cable_profile_save", JSONObject().put("brand", "nueva").put("model", "14").put("per_meter", 2).put("unit", "kg"))
        assertEquals(3, data.cables.size); assertEquals(WeightUnit.KG, data.cables.first().unit)
        assertEquals("INVALID_ARGUMENT", code(writer, "calc_cable_profile_save", JSONObject().put("brand", "Nueva")))
        assertEquals("INVALID_ARGUMENT", code(writer, "calc_cable_profile_save", JSONObject().put("brand", " ").put("per_meter", 1)))
        assertEquals("INVALID_ARGUMENT", code(writer, "calc_cable_profile_save", JSONObject().put("brand", "X").put("sample_m", 0).put("sample_weight", 1)))
    }
}
