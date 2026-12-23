package com.zirakusa.calculadora

import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.engine.CableMeasurement
import com.zirakusa.calculadora.engine.CableProfile
import com.zirakusa.calculadora.engine.CableWeight
import com.zirakusa.calculadora.engine.WeightUnit
import com.zirakusa.calculadora.engine.Rates
import com.zirakusa.calculadora.mcp.CalcData
import com.zirakusa.calculadora.mcp.CalcMcp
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

/** The calculator's tools for Arka, answered in the app (no server): list, good calls, bad arguments and «not found». */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class McpTest {
    private val data = object : CalcData {
        var history = listOf(Entry("720+100", "820", 0), Entry("60×12", "720", 0))
        var typed: Pair<String, Boolean>? = null
        override fun history() = history
        var asks = 0
        var answer = com.zirakusa.calculadora.data.Asked.WAITING
        override fun ask(ask: com.zirakusa.calculadora.data.Ask) = answer.also { if (it == com.zirakusa.calculadora.data.Asked.WAITING) asks++ }
        override suspend fun rates(fresh: Boolean) = Rates("USD", mapOf("EUR" to BigDecimal("0.9"), "MXN" to BigDecimal("18")), 1_763_596_800)
        var draftOnScreen = false
        override fun type(expression: String, equals: Boolean): String? {
            if (draftOnScreen) throw com.zirakusa.calculadora.engine.CalcError("DRAFT_ON_SCREEN", "unfinished")
            typed = expression to equals; return if (equals) "42" else null
        }
        var cables = listOf(CableProfile("a", "Incablable", "12 AWG", 1.0, WeightUnit.LB), CableProfile("b", "Cobrex", "", 0.05, WeightUnit.KG))
        override fun cableProfiles() = cables
        override fun saveCableProfile(profile: CableProfile) { cables = CableWeight.add(cables, profile) }
        override fun cableHistory() = listOf(CableMeasurement(0, "Incablable", "12 AWG", 8.0, 0.5, WeightUnit.LB, 1.0, 7.5))
    }

    private fun rpc(method: String, params: JSONObject = JSONObject()) = JSONObject(CalcMcp.answer(
        JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", method).put("params", params).toString(), data)!!).getJSONObject("result")
    private fun tool(name: String, args: JSONObject) = rpc("tools/call", JSONObject().put("name", name).put("arguments", args))
    private fun ok(name: String, args: JSONObject) = tool(name, args).also { assertFalse(it.toString(), it.optBoolean("isError")) }.getJSONObject("structuredContent")
    private fun code(name: String, args: JSONObject) = tool(name, args).also { assertTrue(it.optBoolean("isError")) }
        .getJSONObject("structuredContent").getJSONObject("error").getString("code")

    /** Every tool is listed; the ones that change something say so, so Arka asks before using them. */
    @Test fun toolsAreListedWithTheirHints() {
        val tools = rpc("tools/list").getJSONArray("tools")
        val byName = (0 until tools.length()).map { tools.getJSONObject(it) }.associateBy { it.getString("name") }
        assertTrue(byName.keys.containsAll(listOf("calc_multiply", "calc_convert_currency", "calc_type", "calc_cable_meters")))
        assertFalse(byName.getValue("calc_type").getJSONObject("annotations").getBoolean("readOnlyHint"))
        assertTrue(byName.getValue("calc_add").getJSONObject("annotations").getBoolean("readOnlyHint"))
        assertEquals("calculadora", rpc("initialize").getJSONObject("serverInfo").getString("name"))
        assertEquals(-32601, JSONObject(CalcMcp.answer("""{"jsonrpc":"2.0","id":2,"method":"nada"}""", data)!!).getJSONObject("error").getInt("code"))
        assertEquals(-32700, JSONObject(CalcMcp.answer("no es json", data)!!).getJSONObject("error").getInt("code"))
        assertEquals(null, CalcMcp.answer("""{"jsonrpc":"2.0","method":"notifications/initialized"}""", data))
    }

    /** Profesiones › Electricidad › Caída de tensión, for the AI: list, good call, bad arguments and «not found». */
    @Test fun voltageDropTool() {
        assertTrue(rpc("tools/list").getJSONArray("tools").toString().contains("calc_voltage_drop"))
        val r = ok("calc_voltage_drop", JSONObject().put("power_w", 1500).put("voltage_v", 120).put("distance_m", "30").put("gauge_awg", 12))
        assertEquals("12.5", r.getString("current_a")); assertEquals("4.75", r.getString("drop_v"))
        assertEquals("115.25", r.getString("voltage_at_load_v")); assertEquals("3.96", r.getString("drop_percent"))
        assertEquals("medium", r.getString("level")); assertEquals(10, r.getInt("suggested_awg"))
        assertEquals("single", r.getString("phase"))
        val tri = ok("calc_voltage_drop", JSONObject().put("power_w", 10000).put("voltage_v", 220).put("distance_m", 50).put("gauge_awg", 8).put("phase", "three"))
        assertEquals("safe", tri.getString("level"))
        assertEquals("INVALID_ARGUMENT", code("calc_voltage_drop", JSONObject().put("power_w", "mucho").put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 12)))
        assertEquals("INVALID_ARGUMENT", code("calc_voltage_drop", JSONObject().put("power_w", 0).put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 12)))
        assertEquals("INVALID_ARGUMENT", code("calc_voltage_drop", JSONObject().put("power_w", 100).put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 12).put("phase", "dos")))
        assertEquals("TOO_BIG", code("calc_voltage_drop", JSONObject().put("power_w", 100).put("voltage_v", 120).put("distance_m", 99999).put("gauge_awg", 12)))
        assertEquals("UNKNOWN_GAUGE", code("calc_voltage_drop", JSONObject().put("power_w", 100).put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 13)))
        // Optional power factor: off (1) unless given.
        assertEquals("1", r.getString("power_factor"))
        val pf = ok("calc_voltage_drop", JSONObject().put("power_w", 1500).put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 12).put("power_factor", "0.85"))
        assertEquals("14.71", pf.getString("current_a")); assertEquals("4.65", pf.getString("drop_percent")); assertEquals("0.85", pf.getString("power_factor"))
        assertEquals("INVALID_ARGUMENT", code("calc_voltage_drop", JSONObject().put("power_w", 1500).put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 12).put("power_factor", 1.5)))
        assertEquals("INVALID_ARGUMENT", code("calc_voltage_drop", JSONObject().put("power_w", 1500).put("voltage_v", 120).put("distance_m", 30).put("gauge_awg", 12).put("power_factor", "alto")))
    }

    @Test fun ledResistorTool() {
        assertTrue(rpc("tools/list").getJSONArray("tools").toString().contains("calc_led_resistor"))
        val red = ok("calc_led_resistor", JSONObject().put("supply_v", 5).put("led_color", "red"))
        assertEquals("160", red.getString("exact_ohms")); assertEquals("160 Ω", red.getString("standard"))
        assertEquals("20", red.getString("current_ma")); assertEquals("1/4", red.getString("rating_w")); assertEquals("1.8", red.getString("led_v"))
        val white = ok("calc_led_resistor", JSONObject().put("supply_v", "12").put("led_v", 3.2).put("current_ma", 20))
        assertEquals("430", white.getString("standard_ohms")); assertEquals("1/2", white.getString("rating_w"))
        // Bad arguments: no LED voltage, a word, an LED above the supply, too much current.
        assertEquals("INVALID_ARGUMENT", code("calc_led_resistor", JSONObject().put("supply_v", 5)))
        assertEquals("INVALID_ARGUMENT", code("calc_led_resistor", JSONObject().put("supply_v", "cinco").put("led_color", "red")))
        assertEquals("LED_ABOVE_SUPPLY", code("calc_led_resistor", JSONObject().put("supply_v", 3).put("led_color", "white")))
        assertEquals("TOO_BIG", code("calc_led_resistor", JSONObject().put("supply_v", 5).put("led_color", "red").put("current_ma", 9999)))
        // Not found: a colour without a preset.
        assertEquals("UNKNOWN_COLOR", code("calc_led_resistor", JSONObject().put("supply_v", 5).put("led_color", "ultravioleta")))
    }

    @Test fun operationsAreExactAndGoThroughTheEngine() {
        assertEquals("0.3", ok("calc_add", JSONObject().put("numbers", JSONArray(listOf("0.1", 0.2)))).getString("result"))
        assertEquals("-7", ok("calc_subtract", JSONObject().put("a", 3).put("b", 10)).getString("result"))
        assertEquals("150", ok("calc_multiply", JSONObject().put("numbers", JSONArray(listOf(2, 3, 25)))).getString("result"))
        assertEquals("0.333333333333", ok("calc_divide", JSONObject().put("a", 1).put("b", 3)).getString("result"))
        assertEquals("30", ok("calc_percent", JSONObject().put("percent", 15).put("of", 200)).getString("result"))
        assertEquals("1024", ok("calc_power", JSONObject().put("base", 2).put("exponent", 10)).getString("result"))
        assertEquals("110", ok("calc_evaluate", JSONObject().put("expression", "100+10%")).getString("result"))
        assertEquals("1", ok("calc_evaluate", JSONObject().put("expression", "2×sin(30)")).getString("result"))
    }

    @Test fun badInputIsAnErrorCodeNeverCode() {
        assertEquals("DIVISION_BY_ZERO", code("calc_divide", JSONObject().put("a", 1).put("b", 0)))
        assertEquals("INVALID_ARGUMENT", code("calc_add", JSONObject().put("numbers", JSONArray(listOf("1", "2);x")))))
        assertEquals("INVALID_ARGUMENT", code("calc_add", JSONObject().put("numbers", JSONArray(listOf(1)))))
        assertEquals("INVALID_ARGUMENT", code("calc_subtract", JSONObject().put("a", "uno").put("b", 1)))
        assertEquals("DOMAIN", code("calc_sqrt", JSONObject().put("x", -4)))
        assertEquals("SYNTAX", code("calc_evaluate", JSONObject().put("expression", "Runtime.exec()")))
        assertEquals("UNKNOWN_TOOL", code("calc_hack", JSONObject()))
    }

    @Test fun historyCurrenciesAndUnits() {
        assertEquals(1, ok("calc_history", JSONObject().put("query", "720+")).getInt("total"))
        assertEquals("90", ok("calc_convert_currency", JSONObject().put("amount", 100).put("from", "usd").put("to", "EUR")).getString("result"))
        assertEquals("UNKNOWN_CURRENCY", code("calc_convert_currency", JSONObject().put("amount", 1).put("from", "USD").put("to", "ZZZ")))
        assertEquals("1.609344", ok("calc_convert_units", JSONObject().put("value", 1).put("category", "length").put("from", "mi").put("to", "km")).getString("result"))
        assertEquals("INVALID_ARGUMENT", code("calc_convert_units", JSONObject().put("value", 1).put("category", "LENGTH").put("from", "mi").put("to", "kg")))
        assertTrue(ok("calc_units", JSONObject()).has("TEMPERATURE"))
    }

    @Test fun typingAndClearing() {
        assertEquals("42", ok("calc_type", JSONObject().put("expression", "6*7").put("equals", true)).getString("result"))
        assertEquals("6*7" to true, data.typed)
        assertEquals("INVALID_ARGUMENT", code("calc_type", JSONObject().put("expression", "<script>")))
        // Over 3000 characters: TOO_LONG, never cut short (calc_evaluate too).
        val long = "1+".repeat(1500) + "1"
        assertEquals("TOO_LONG", code("calc_type", JSONObject().put("expression", long)))
        assertEquals("6*7" to true, data.typed)
        assertEquals("TOO_LONG", code("calc_evaluate", JSONObject().put("expression", long)))
        assertEquals("1500", ok("calc_evaluate", JSONObject().put("expression", "1+".repeat(1499) + "1")).getString("result")) // 2999 characters
        // A draft without a result on the screen is never replaced.
        data.draftOnScreen = true
        assertEquals("DRAFT_ON_SCREEN", code("calc_type", JSONObject().put("expression", "1+1")))
        data.draftOnScreen = false
        // calc_history_clear only asks on the phone: nothing is erased by the tool itself.
        val asked = ok("calc_history_clear", JSONObject())
        assertTrue(asked.getBoolean("needs_confirmation")); assertFalse(asked.getBoolean("done"))
        assertEquals(1, data.asks); assertEquals(2, data.history.size)
        data.answer = com.zirakusa.calculadora.data.Asked.SILENT; assertEquals("NOTIFICATIONS_OFF", code("calc_history_clear", JSONObject()))
        data.answer = com.zirakusa.calculadora.data.Asked.TOO_MANY; assertEquals("TOO_MANY", code("calc_history_clear", JSONObject()))
        data.history = emptyList(); assertFalse(ok("calc_history_clear", JSONObject()).getBoolean("needs_confirmation"))
    }

    /** Profesiones › Electricidad › Metros de cable por peso: list, good calls, bad arguments and «not found». */
    @Test fun cableWeightTools() {
        val list = rpc("tools/list").getJSONArray("tools").toString()
        assertTrue(list.contains("calc_cable_meters")); assertTrue(list.contains("calc_cable_profiles")); assertTrue(list.contains("calc_cable_history"))
        assertTrue(list.contains("calc_cable_profile_save"))
        // 8 lb of «Incablable» (1 lb/m) on a 0,5 lb spool: 7,5 m.
        val r = ok("calc_cable_meters", JSONObject().put("brand", "incablable").put("weight", 8).put("tare", "0.5"))
        assertEquals("7.5", r.getString("meters")); assertEquals("lb", r.getString("unit")); assertEquals("12 AWG", r.getJSONObject("cable").getString("model"))
        // Weight given in kg for a cable saved in kg; and a cable saved in kg weighed in lb (converted).
        assertEquals("20", ok("calc_cable_meters", JSONObject().put("brand", "Cobrex").put("weight", 1)).getString("meters"))
        assertEquals("9.07", ok("calc_cable_meters", JSONObject().put("brand", "Cobrex").put("weight", 1).put("unit", "lb")).getString("meters"))
        assertEquals("40", ok("calc_cable_meters", JSONObject().put("per_meter", 0.25).put("weight", 10)).getString("meters"))
        assertEquals(2, ok("calc_cable_profiles", JSONObject()).getJSONArray("cables").length())
        assertEquals("7.5", ok("calc_cable_history", JSONObject().put("query", "incab")).getJSONArray("measurements").getJSONObject(0).getString("meters"))
        assertEquals("INVALID_ARGUMENT", code("calc_cable_meters", JSONObject().put("weight", 8)))
        assertEquals("INVALID_ARGUMENT", code("calc_cable_meters", JSONObject().put("brand", "Incablable").put("weight", "ocho")))
        assertEquals("INVALID_ARGUMENT", code("calc_cable_meters", JSONObject().put("brand", "Incablable").put("weight", 8).put("unit", "oz")))
        assertEquals("TARE_ABOVE_WEIGHT", code("calc_cable_meters", JSONObject().put("brand", "Incablable").put("weight", 8).put("tare", 9)))
        assertEquals("UNKNOWN_CABLE", code("calc_cable_meters", JSONObject().put("brand", "Nadie").put("weight", 8)))
        assertEquals("UNKNOWN_CABLE", code("calc_cable_meters", JSONObject().put("brand", "Incablable").put("model", "6 AWG").put("weight", 8)))
        // Calibration: 3 m weigh 1.5 lb → 0.5 lb/m.
        val saved = ok("calc_cable_profile_save", JSONObject().put("brand", "Nueva").put("model", "14").put("sample_m", 3).put("sample_weight", 1.5))
        assertEquals("0.5", saved.getJSONObject("cable").getString("per_meter"))
        assertEquals("16", ok("calc_cable_meters", JSONObject().put("brand", "Nueva").put("weight", 8)).getString("meters"))
        // Saving the same brand and model again adds a new cable and keeps the earlier one (never overwrites).
        val again = ok("calc_cable_profile_save", JSONObject().put("brand", "nueva").put("model", "14").put("per_meter", 2).put("unit", "kg"))
        assertTrue(again.getBoolean("earlier_kept"))
        assertEquals(4, data.cables.size); assertEquals(WeightUnit.KG, data.cables.first().unit)
        assertEquals(0.5, data.cables[1].perMeter, 1e-9)
        assertEquals("4", ok("calc_cable_meters", JSONObject().put("brand", "Nueva").put("weight", 8)).getString("meters")) // newest is used
        // Full: refused with FULL, and nothing is pushed out.
        val before = data.cables
        data.cables = before + List(CableWeight.MAX_PROFILES - before.size) { CableWeight.profile("f$it", "Relleno$it", "", 1.0, WeightUnit.LB) }
        val full = data.cables
        assertEquals("FULL", code("calc_cable_profile_save", JSONObject().put("brand", "Otra").put("per_meter", 1)))
        assertEquals(full, data.cables)
        assertEquals("INVALID_ARGUMENT", code("calc_cable_profile_save", JSONObject().put("brand", "Nueva")))
        assertEquals("INVALID_ARGUMENT", code("calc_cable_profile_save", JSONObject().put("brand", " ").put("per_meter", 1)))
        assertEquals("INVALID_ARGUMENT", code("calc_cable_profile_save", JSONObject().put("brand", "X").put("sample_m", 0).put("sample_weight", 1)))
    }

    /** Profesiones › Electricidad › Peso de cable por metros (catálogo Incable / Conelsa). */
    @Test fun cableCatalogAndWeightTools() {
        val list = rpc("tools/list").getJSONArray("tools").toString()
        assertTrue(list.contains("calc_cable_catalog")); assertTrue(list.contains("calc_cable_weight"))
        // Catalog: 8 entries, includes Incable and Conelsa.
        val catalog = ok("calc_cable_catalog", JSONObject()).getJSONArray("catalog")
        assertEquals(8, catalog.length())
        val brands = (0 until catalog.length()).map { catalog.getJSONObject(it).getString("brand") }.distinct()
        assertTrue(brands.containsAll(listOf("Incable", "Conelsa")))
        // Good call: Incable N°14, 100 m → 9.50 lb.
        val r = ok("calc_cable_weight", JSONObject().put("brand", "Incable").put("gauge", 14).put("meters", 100))
        assertEquals("9.5", r.getString("weight_lb"))
        assertEquals("Incable", r.getString("brand")); assertEquals(14, r.getInt("gauge"))
        // 50 m → 4.75 lb.
        assertEquals("4.75", ok("calc_cable_weight", JSONObject().put("brand", "incable").put("gauge", 14).put("meters", 50)).getString("weight_lb"))
        // Conelsa N°8, 100 m → 19.50 lb.
        assertEquals("19.5", ok("calc_cable_weight", JSONObject().put("brand", "Conelsa").put("gauge", 8).put("meters", 100)).getString("weight_lb"))
        // Bad arguments.
        assertEquals("INVALID_ARGUMENT", code("calc_cable_weight", JSONObject().put("brand", "Incable").put("gauge", 14).put("meters", 0)))
        assertEquals("INVALID_ARGUMENT", code("calc_cable_weight", JSONObject().put("brand", "Incable").put("gauge", 14).put("meters", "mucho")))
        // Not found.
        assertEquals("UNKNOWN_CABLE", code("calc_cable_weight", JSONObject().put("brand", "Otra").put("gauge", 14).put("meters", 50)))
        assertEquals("UNKNOWN_CABLE", code("calc_cable_weight", JSONObject().put("brand", "Incable").put("gauge", 6).put("meters", 50)))
    }

    /** calc_evaluate in radians or degrees, the inverses, eˣ/10ˣ, the screen's grouping by language, and bad arguments. */
    @Test fun evaluateWithAnglesInversesAndLocale() {
        val listed = rpc("tools/list").getJSONArray("tools")
        val evaluate = (0 until listed.length()).map { listed.getJSONObject(it) }.first { it.getString("name") == "calc_evaluate" }
        val props = evaluate.getJSONObject("inputSchema").getJSONObject("properties")
        assertTrue(props.has("angle")); assertTrue(props.has("locale"))
        assertTrue(evaluate.getJSONObject("annotations").getBoolean("readOnlyHint"))
        assertEquals("30", ok("calc_evaluate", JSONObject().put("expression", "asin(0.5)")).getString("result"))
        assertEquals("deg", ok("calc_evaluate", JSONObject().put("expression", "1+1")).getString("angle"))
        val rad = ok("calc_evaluate", JSONObject().put("expression", "sin(π/6)").put("angle", "RAD"))
        assertEquals("0.5", rad.getString("result")); assertEquals("rad", rad.getString("angle"))
        assertEquals("1.570796326795", ok("calc_evaluate", JSONObject().put("expression", "sin⁻¹(1)").put("angle", "rad")).getString("result"))
        assertEquals("1000", ok("calc_evaluate", JSONObject().put("expression", "10^(3)")).getString("result"))
        assertEquals("1.234.567,5", ok("calc_evaluate", JSONObject().put("expression", "1234567+0.5").put("locale", "es")).getString("display"))
        assertEquals("1,234,567.5", ok("calc_evaluate", JSONObject().put("expression", "1234567+0.5").put("locale", "en-US")).getString("display"))
        assertFalse(ok("calc_evaluate", JSONObject().put("expression", "2+2")).has("display"))
        // Bad arguments and domain errors.
        assertEquals("INVALID_ARGUMENT", code("calc_evaluate", JSONObject().put("expression", "1").put("angle", "grad")))
        assertEquals("INVALID_ARGUMENT", code("calc_evaluate", JSONObject().put("expression", "1").put("locale", "no es un idioma")))
        assertEquals("INVALID_ARGUMENT", code("calc_evaluate", JSONObject().put("angle", "rad")))
        assertEquals("DOMAIN", code("calc_evaluate", JSONObject().put("expression", "acos(2)")))
        assertEquals("DOMAIN", code("calc_evaluate", JSONObject().put("expression", "tan(π/2)").put("angle", "rad")))
        assertEquals("UNDEFINED", code("calc_evaluate", JSONObject().put("expression", "0/0")))
        // The history says which unit a trigonometric entry used.
        data.history = listOf(Entry("sin(30)", "0.5", 0, angle = "DEG"))
        assertEquals("deg", ok("calc_history", JSONObject()).getJSONArray("entries").getJSONObject(0).getString("angle"))
    }

    /** New units through calc_convert_units / calc_units, and the approximate built-in rates before the first download. */
    @Test fun newUnitsAndFactoryRates() {
        assertEquals("-40", ok("calc_convert_units", JSONObject().put("value", -40).put("category", "temperature").put("from", "°C").put("to", "°F")).getString("result"))
        assertEquals("491.67", ok("calc_convert_units", JSONObject().put("value", 0).put("category", "TEMPERATURE").put("from", "°C").put("to", "°R")).getString("result"))
        assertTrue(ok("calc_units", JSONObject()).getJSONArray("VOLUME").toString().contains("gal imp"))
        assertEquals("INVALID_ARGUMENT", code("calc_convert_units", JSONObject().put("value", "frío").put("category", "TEMPERATURE").put("from", "°C").put("to", "K")))
        assertFalse(ok("calc_convert_currency", JSONObject().put("amount", 1).put("from", "USD").put("to", "EUR")).getBoolean("approximate"))
        val factory = object : CalcData by data { override suspend fun rates(fresh: Boolean) = Rates.FACTORY }
        val reply = JSONObject(CalcMcp.answer(JSONObject().put("jsonrpc", "2.0").put("id", 3).put("method", "tools/call")
            .put("params", JSONObject().put("name", "calc_convert_currency").put("arguments", JSONObject().put("amount", 100).put("from", "USD").put("to", "EUR")))
            .toString(), factory)!!).getJSONObject("result").getJSONObject("structuredContent")
        assertEquals("88", reply.getString("result")); assertTrue(reply.getBoolean("approximate"))
    }
}
