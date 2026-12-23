package com.zirakusa.calculadora.mcp

import com.zirakusa.calculadora.data.Ask
import com.zirakusa.calculadora.data.Asked
import com.zirakusa.calculadora.data.Secrets
import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.engine.Angle
import com.zirakusa.calculadora.engine.CableMeasurement
import com.zirakusa.calculadora.engine.CableProfile
import com.zirakusa.calculadora.engine.CableWeight
import com.zirakusa.calculadora.engine.CalcError
import com.zirakusa.calculadora.engine.Calculator
import com.zirakusa.calculadora.engine.Category
import com.zirakusa.calculadora.engine.Gauge
import com.zirakusa.calculadora.engine.LedColor
import com.zirakusa.calculadora.engine.LedResistor
import com.zirakusa.calculadora.engine.Phase
import com.zirakusa.calculadora.engine.NumberStyle
import com.zirakusa.calculadora.engine.Rates
import com.zirakusa.calculadora.engine.Units
import com.zirakusa.calculadora.engine.VoltageDrop
import com.zirakusa.calculadora.engine.WeightUnit
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.time.Instant
import java.util.Locale

/** What the tools read and change; the app gives the real one, tests a fake. */
interface CalcData {
    fun history(): List<Entry>
    /** Leaves [ask] waiting for the person, who answers inside the app: a tool never erases. */
    fun ask(ask: Ask): Asked
    /** The saved rates; refreshed from the provider first when [fresh] and they are older than a day. */
    suspend fun rates(fresh: Boolean): Rates?
    /** Writes [expression] on the calculator's screen; with [equals] presses «=» (saved in the history like a user's). */
    fun type(expression: String, equals: Boolean): String?
    /** Metros de cable por peso: the saved cables, adding one (never replaces nor pushes out; FULL at 50) and the measurements. */
    fun cableProfiles(): List<CableProfile>
    fun saveCableProfile(profile: CableProfile)
    fun cableHistory(): List<CableMeasurement>
}

/** An expected failure the AI can read (structuredContent.error.code), never a crash. */
class ToolFailure(val code: String, message: String) : Exception(message)

/**
 * The calculator's MCP tools. Every calculation goes through engine/Calculator (never eval): the simple operations
 * build an expression only from validated numbers. [Tool.write]: the tool changes something (Arka asks before using it).
 */
object CalcTools {
    class Tool(val name: String, val description: String, val write: Boolean, val schema: JSONObject)

    private val NUMBER = Regex("^-?\\d{1,30}(\\.\\d{1,30})?$")
    private fun schema(vararg props: Pair<String, JSONObject>, required: List<String> = emptyList()) = JSONObject()
        .put("type", "object").put("properties", JSONObject().apply { props.forEach { (k, v) -> put(k, v) } })
        .put("required", JSONArray(required)).put("additionalProperties", false)
    private fun str(d: String) = JSONObject().put("type", "string").put("description", d)
    private fun num(d: String) = JSONObject().put("type", listOf("number", "string").let(::JSONArray)).put("description", "$d (use . for decimals)")
    private fun nums(d: String) = JSONObject().put("type", "array").put("minItems", 2).put("maxItems", 50).put("items", num("A number")).put("description", d)

    val all = listOf(
        Tool("calc_evaluate", "Solve an expression exactly: + - * / (or × ÷ −), %, parentheses, ^, !, √, sin cos tan and their inverses " +
            "asin acos atan (or sin⁻¹…), ln, log, π, e; eˣ is e^x and 10ˣ is 10^x. Angles in degrees unless angle is 'rad'. " +
            "'100+10%' is 110 like a pocket calculator. With locale (e.g. es, en-US) also returns the result as the screen writes it " +
            "(grouped thousands). Returns the result or an error code (DOMAIN, DIVISION_BY_ZERO, UNDEFINED, TOO_BIG…).", false,
            schema("expression" to str("e.g. (12.5*4)+3^2, 2×sin(30) or asin(0.5)"),
                "angle" to JSONObject().put("type", "string").put("enum", JSONArray(listOf("deg", "rad"))).put("description", "deg (default) or rad"),
                "locale" to str("Optional BCP 47 language tag for 'display', e.g. es, en-US, de"), required = listOf("expression"))),
        Tool("calc_add", "Add numbers.", false, schema("numbers" to nums("Numbers to add"), required = listOf("numbers"))),
        Tool("calc_subtract", "a − b.", false, schema("a" to num("Minuend"), "b" to num("Subtrahend"), required = listOf("a", "b"))),
        Tool("calc_multiply", "Multiply numbers.", false, schema("numbers" to nums("Numbers to multiply"), required = listOf("numbers"))),
        Tool("calc_divide", "a ÷ b (exact, up to 34 digits).", false, schema("a" to num("Dividend"), "b" to num("Divisor"), required = listOf("a", "b"))),
        Tool("calc_percent", "percent % of a number (e.g. 15 % of 200 = 30).", false,
            schema("percent" to num("The percent"), "of" to num("The number"), required = listOf("percent", "of"))),
        Tool("calc_power", "base ^ exponent.", false, schema("base" to num("Base"), "exponent" to num("Exponent"), required = listOf("base", "exponent"))),
        Tool("calc_sqrt", "Square root.", false, schema("x" to num("Number (0 or more)"), required = listOf("x"))),
        Tool("calc_history", "The calculator's history, newest first: what the user (or an AI) calculated.", false,
            schema("query" to str("Only entries containing this text"), "limit" to JSONObject().put("type", "integer").put("minimum", 1).put("maximum", 100))),
        Tool("calc_convert_currency", "Convert money with the latest saved exchange rates (refreshed if older than a day). Before the " +
            "first download the app's approximate built-in table is used and the reply says approximate=true.", false,
            schema("amount" to num("Amount"), "from" to str("ISO code, e.g. USD"), "to" to str("ISO code, e.g. EUR"), required = listOf("amount", "from", "to"))),
        Tool("calc_currencies", "Currency codes available for calc_convert_currency and when the rates were updated.", false, schema()),
        Tool("calc_convert_units", "Convert units: LENGTH, MASS, TEMPERATURE, AREA, VOLUME, SPEED, DATA, TIME (see calc_units).", false,
            schema("value" to num("Value"), "category" to str("e.g. LENGTH"), "from" to str("Unit symbol, e.g. km"), "to" to str("Unit symbol, e.g. mi"),
                required = listOf("value", "category", "from", "to"))),
        Tool("calc_units", "The unit categories and the symbols of each.", false, schema()),
        Tool("calc_voltage_drop", "Profesiones › Electricidad: voltage drop on a copper cable (NEC table 8, 75 °C, power factor 1 unless given). " +
            "Returns current (A), drop (V), voltage at the load, drop % and level: safe ≤3 %, medium ≤5 %, caution ≤8 %, critical >8 %; " +
            "plus the thinnest gauge that keeps it ≤3 %.", false,
            schema("power_w" to num("Load power in watts"), "voltage_v" to num("Supply voltage, e.g. 120, 220, 12"),
                "distance_m" to num("One-way cable length in metres"),
                "gauge_awg" to JSONObject().put("type", "integer").put("enum", JSONArray(Gauge.entries.map { it.awg })).put("description", "Copper AWG gauge, 14 to 2"),
                "phase" to JSONObject().put("type", "string").put("enum", JSONArray(Phase.entries.map { it.key })).put("description", "single (default, also DC) or three"),
                "power_factor" to num("Optional power factor, 0.1 to 1 (default 1, e.g. 0.85 for motors)"),
                required = listOf("power_w", "voltage_v", "distance_m", "gauge_awg"))),
        Tool("calc_led_resistor", "Profesiones › Electrónica: the series resistor for an LED (Ohm's law, R = (supply − LED) / I). " +
            "Returns the exact resistance, the nearest standard E24 value, the real current and power with it, and the rating to buy (1/4 W, 1/2 W…).", false,
            schema("supply_v" to num("Supply voltage, e.g. 3.3, 5, 12, 24"),
                "led_v" to num("LED forward voltage; optional if led_color is given"),
                "led_color" to JSONObject().put("type", "string").put("enum", JSONArray(listOf("red", "green", "yellow", "white", "blue")))
                    .put("description", "Preset: red 1.8 V, green/yellow 2.1 V, white/blue 3.2 V"),
                "current_ma" to num("LED current in mA (default 20)"),
                required = listOf("supply_v"))),
        Tool("calc_cable_meters", "Profesiones › Electricidad: how many metres of cable a roll has from its weight: " +
            "(weight − tare) ÷ weight per metre. Use a saved cable (brand, optional model; see calc_cable_profiles) or give per_meter.", false,
            schema("weight" to num("The roll's total weight"), "tare" to num("Optional weight of the empty spool (default 0)"),
                "brand" to str("A saved cable's brand, e.g. Incablable"), "model" to str("Optional model or gauge of that brand"),
                "per_meter" to num("Weight of one metre, if no saved cable is used"),
                "unit" to JSONObject().put("type", "string").put("enum", JSONArray(WeightUnit.entries.map { it.key }))
                    .put("description", "Unit of weight and tare: lb or kg (default: the saved cable's, or lb)"),
                required = listOf("weight"))),
        Tool("calc_cable_profiles", "The saved cables (brand, model/gauge, weight per metre and unit) for calc_cable_meters.", false, schema()),
        Tool("calc_cable_history", "The saved cable measurements, newest first: date, cable, weight, tare and metres.", false,
            schema("query" to str("Only this brand or model"), "limit" to JSONObject().put("type", "integer").put("minimum", 1).put("maximum", 100))),
        Tool("calc_cable_profile_save", "Save a cable (brand and model/gauge) with its weight per metre, or calibrate it from a sample: " +
            "sample_m metres weigh sample_weight. Always added as a new cable (newest first, used from then on); a saved cable is never " +
            "replaced or removed, and with 50 saved it fails with FULL.", true,
            schema("brand" to str("Brand, e.g. Incablable"), "model" to str("Optional model or gauge, e.g. 12 AWG"),
                "per_meter" to num("Weight of one metre"), "sample_m" to num("Calibration: metres of the sample"),
                "sample_weight" to num("Calibration: what the sample weighs"),
                "unit" to JSONObject().put("type", "string").put("enum", JSONArray(WeightUnit.entries.map { it.key })).put("description", "lb (default) or kg"),
                required = listOf("brand"))),
        Tool("calc_cable_catalog", "Profesiones › Electricidad: the built-in cable catalog (Incable and Conelsa, N° 8–14) " +
            "with the weight per 100 metres in pounds. Use for calc_cable_weight.", false, schema()),
        Tool("calc_cable_weight", "Profesiones › Electricidad: weight in pounds of a given length of cable from the built-in catalog. " +
            "brand: Incable or Conelsa. gauge: 8, 10, 12 or 14. meters: the length needed.", false,
            schema("brand" to str("Incable or Conelsa"), "gauge" to JSONObject().put("type", "integer").put("enum", JSONArray(listOf(8, 10, 12, 14))).put("description", "AWG gauge"),
                "meters" to num("Length in metres"),
                required = listOf("brand", "gauge", "meters"))),
        Tool("calc_type", "Write an expression on the calculator's screen, as if typed; with equals=true also press «=» (saved in the history). " +
            "An unfinished calculation on the screen goes to the history first; one without a result yet (e.g. «7×») is never replaced: DRAFT_ON_SCREEN.",
            true, schema("expression" to str("What to type"), "equals" to JSONObject().put("type", "boolean"), required = listOf("expression"))),
        Tool("calc_history_clear", "Ask the person to erase the calculator's history. Nothing is erased (needs_confirmation) until they read it and " +
            "confirm it inside Calculadora.", true, schema()),
    )

    suspend fun call(name: String, args: JSONObject, data: CalcData): JSONObject {
        if (all.none { it.name == name }) throw ToolFailure("UNKNOWN_TOOL", "No tool called $name.")
        return when (name) {
            "calc_evaluate" -> {
                val angle = if (args.has("angle")) Angle.of(args.optString("angle")) ?: throw bad("angle is deg or rad.") else Angle.DEG
                val locale = if (args.has("locale")) args.optString("locale").trim().takeIf { LOCALE.matches(it) }?.let(Locale::forLanguageTag)
                    ?.takeIf { it.language.isNotEmpty() } ?: throw bad("locale must be a language tag such as es or en-US.") else null
                solve(args.optString("expression").ifBlank { throw bad("expression is required.") }, angle).apply {
                    put("angle", angle.name.lowercase())
                    locale?.let { put("display", NumberStyle.of(it).result(getString("result"))) }
                }
            }
            "calc_add" -> solve(list(args).joinToString("+") { wrap(it) })
            "calc_multiply" -> solve(list(args).joinToString("*") { wrap(it) })
            "calc_subtract" -> solve("${wrap(n(args, "a"))}-${wrap(n(args, "b"))}")
            "calc_divide" -> solve("${wrap(n(args, "a"))}/${wrap(n(args, "b"))}")
            "calc_percent" -> solve("${wrap(n(args, "of"))}*${wrap(n(args, "percent"))}/100")
            "calc_power" -> solve("${wrap(n(args, "base"))}^${wrap(n(args, "exponent"))}")
            "calc_sqrt" -> solve("√${wrap(n(args, "x"))}")
            "calc_history" -> {
                val query = args.optString("query").trim()
                val found = data.history().filter { query.isEmpty() || it.expression.contains(query) || it.result.contains(query) }
                JSONObject().put("total", found.size).put("entries", JSONArray(found.take(args.optInt("limit", 20).coerceIn(1, 100)).map {
                    JSONObject().put("expression", it.expression).put("result", it.result).put("at", Instant.ofEpochMilli(it.at).toString())
                        .apply { it.angle?.let { a -> put("angle", a.lowercase()) } }
                }))
            }
            "calc_convert_currency" -> {
                val rates = data.rates(fresh = true) ?: throw ToolFailure("NO_RATES", "No exchange rates yet: the phone needs internet once.")
                val from = code(args, "from"); val to = code(args, "to")
                val value = rates.convert(BigDecimal(n(args, "amount")), from, to)
                    ?: throw ToolFailure("UNKNOWN_CURRENCY", "Unknown currency (see calc_currencies).")
                JSONObject().put("amount", n(args, "amount")).put("from", from).put("to", to).put("result", Calculator.format(value))
                    .put("ratesUpdated", Instant.ofEpochSecond(rates.updatedAt).toString()).put("approximate", rates.factory)
            }
            "calc_currencies" -> {
                val rates = data.rates(fresh = false) ?: throw ToolFailure("NO_RATES", "No exchange rates yet: the phone needs internet once.")
                JSONObject().put("base", rates.base).put("codes", JSONArray((listOf(rates.base) + rates.rates.keys).distinct().sorted()))
                    .put("updated", Instant.ofEpochSecond(rates.updatedAt).toString()).put("approximate", rates.factory)
            }
            "calc_convert_units" -> {
                val category = runCatching { Category.valueOf(args.optString("category").trim().uppercase()) }
                    .getOrElse { throw bad("category is one of ${Category.entries.joinToString()}.") }
                val from = category.units.firstOrNull { it.symbol == args.optString("from").trim() } ?: throw bad("Unknown unit (see calc_units).")
                val to = category.units.firstOrNull { it.symbol == args.optString("to").trim() } ?: throw bad("Unknown unit (see calc_units).")
                JSONObject().put("value", n(args, "value")).put("from", from.symbol).put("to", to.symbol)
                    .put("result", Calculator.format(Units.convert(BigDecimal(n(args, "value")), from, to)))
            }
            "calc_units" -> JSONObject().apply { Category.entries.forEach { c -> put(c.name, JSONArray(c.units.map { it.symbol })) } }
            "calc_voltage_drop" -> {
                val gauge = args.opt("gauge_awg").let { (it as? Number)?.toInt() ?: (it as? String)?.trim()?.toIntOrNull() }
                    ?.let { Gauge.of(it) ?: throw ToolFailure("UNKNOWN_GAUGE", "No copper gauge $it AWG (use 14, 12, 10, 8, 6, 4, 3 or 2).") }
                    ?: throw bad("gauge_awg must be a whole number.")
                val phase = if (args.has("phase")) Phase.of(args.optString("phase").trim().lowercase()) ?: throw bad("phase is single or three.") else Phase.SINGLE
                val pf = if (args.has("power_factor")) n(args, "power_factor").toDouble() else 1.0
                val r = try { VoltageDrop.calculate(n(args, "power_w").toDouble(), n(args, "voltage_v").toDouble(), n(args, "distance_m").toDouble(), gauge, phase, pf) }
                    catch (e: CalcError) { throw ToolFailure(e.code, e.message ?: e.code) }
                JSONObject().put("current_a", VoltageDrop.format(r.current, comma = false)).put("drop_v", VoltageDrop.format(r.drop, comma = false))
                    .put("voltage_at_load_v", VoltageDrop.format(r.atLoad, comma = false)).put("drop_percent", VoltageDrop.format(r.percent, comma = false))
                    .put("level", r.level.key).put("gauge", JSONObject().put("awg", gauge.awg).put("mm2", gauge.mm2).put("ohms_per_km", gauge.ohmsPerKm))
                    .put("phase", phase.key).put("power_factor", VoltageDrop.format(pf, 2, comma = false))
                    .put("suggested_awg", r.suggested?.awg ?: JSONObject.NULL)
            }
            "calc_led_resistor" -> {
                val color = if (args.has("led_color")) LedColor.of(args.optString("led_color"))
                    ?: throw ToolFailure("UNKNOWN_COLOR", "No LED colour preset «${args.optString("led_color").take(20)}» (use red, green, yellow, white or blue).") else null
                val led = if (args.has("led_v")) n(args, "led_v").toDouble() else color?.volts ?: throw bad("led_v or led_color is required.")
                val ma = if (args.has("current_ma")) n(args, "current_ma").toDouble() else LedResistor.DEFAULT_MA
                val r = try { LedResistor.calculate(n(args, "supply_v").toDouble(), led, ma) } catch (e: CalcError) { throw ToolFailure(e.code, e.message ?: e.code) }
                JSONObject().put("exact_ohms", VoltageDrop.format(r.exact, 2, comma = false)).put("standard_ohms", VoltageDrop.format(r.standard, 2, comma = false))
                    .put("standard", LedResistor.formatOhms(r.standard, comma = false)).put("current_ma", VoltageDrop.format(r.currentMa, 2, comma = false))
                    .put("power_w", VoltageDrop.format(r.watts, 3, comma = false)).put("rating_w", r.wattage.key)
                    .put("led_v", VoltageDrop.format(led, 2, comma = false))
            }
            "calc_cable_meters" -> cableMeters(args, data)
            "calc_cable_profiles" -> JSONObject().put("cables", JSONArray(cables(data).map(::profileJson)))
            "calc_cable_history" -> {
                val query = args.optString("query").trim()
                val found = data.cableHistory().map { it.copy(brand = Secrets.mask(it.brand), model = Secrets.mask(it.model)) }.filter { query.isEmpty() || it.name.contains(query, ignoreCase = true) }
                JSONObject().put("total", found.size).put("measurements", JSONArray(found.take(args.optInt("limit", 20).coerceIn(1, 100)).map {
                    JSONObject().put("at", Instant.ofEpochMilli(it.at).toString()).put("brand", it.brand).put("model", it.model)
                        .put("weight", fmt(it.total)).put("tare", fmt(it.tare)).put("unit", it.unit.key)
                        .put("per_meter", fmt(it.perMeter, 6)).put("meters", fmt(it.meters))
                }))
            }
            "calc_cable_profile_save" -> {
                val unit = unit(args) ?: WeightUnit.LB
                val perMeter = cable {
                    when {
                        args.has("per_meter") -> n(args, "per_meter").toDouble()
                        args.has("sample_m") || args.has("sample_weight") -> CableWeight.calibrate(n(args, "sample_m").toDouble(), n(args, "sample_weight").toDouble())
                        else -> throw bad("per_meter, or sample_m and sample_weight, is required.")
                    }
                }
                val brand = args.optString("brand"); val model = args.optString("model")
                val saved = data.cableProfiles()
                val earlier = saved.any { it.brand.equals(brand.trim(), true) && it.model.equals(model.trim(), true) }
                val profile = cable { CableWeight.profile("c" + System.nanoTime().toString(36), brand, model, perMeter, unit) }
                cable { CableWeight.add(saved, profile) } // FULL before writing anything
                data.saveCableProfile(profile)
                JSONObject().put("saved", true).put("earlier_kept", earlier).put("cable", profileJson(profile))
            }
            "calc_cable_catalog" -> JSONObject().put("catalog", JSONArray(CableWeight.CATALOG.map {
                JSONObject().put("brand", it.brand).put("gauge", it.gauge).put("per_100m_lb", fmt(it.per100m)).put("per_meter_lb", fmt(it.perMeter, 4))
            }))
            "calc_cable_weight" -> {
                val brand = args.optString("brand").trim()
                val gauge = args.opt("gauge").let { (it as? Number)?.toInt() ?: (it as? String)?.trim()?.toIntOrNull() }
                    ?: throw bad("gauge must be 8, 10, 12 or 14.")
                val cable = CableWeight.findKnown(brand, gauge)
                    ?: throw ToolFailure("UNKNOWN_CABLE", "No catalog entry for $brand N°$gauge (see calc_cable_catalog).")
                val meters = n(args, "meters").toDouble()
                val weight = cable { CableWeight.weightFromMeters(cable, meters) }
                JSONObject().put("brand", cable.brand).put("gauge", cable.gauge).put("meters", fmt(meters))
                    .put("weight_lb", fmt(weight)).put("per_100m_lb", fmt(cable.per100m)).put("per_meter_lb", fmt(cable.perMeter, 4))
            }
            "calc_type" -> {
                val text = args.optString("expression").trim()
                if (text.length > Calculator.MAX_LENGTH) throw ToolFailure("TOO_LONG", "The expression is longer than ${Calculator.MAX_LENGTH} characters.")
                if (text.isEmpty() || !text.all { it.isDigit() || it in ALLOWED }) throw bad("Only numbers and calculator symbols can be typed.")
                JSONObject().put("typed", text).apply { cable { data.type(text, args.optBoolean("equals")) }?.let { put("result", it) } }
            }
            else -> { // calc_history_clear: only the person erases, inside the app
                val all = data.history()
                if (all.isEmpty()) return JSONObject().put("done", true).put("needs_confirmation", false).put("message", "The history was already empty.")
                when (data.ask(Proposals.clear(all))) {
                    Asked.WAITING -> JSONObject().put("needs_confirmation", true).put("done", false)
                        .put("message", "Nothing was erased. The person has to confirm it inside Calculadora.")
                    Asked.TOO_MANY -> throw ToolFailure("TOO_MANY", "Too many requests: the person has to answer the ones waiting in Calculadora first.")
                    Asked.SILENT -> throw ToolFailure("NOTIFICATIONS_OFF", "Calculadora's notifications are off, so it can't ask the person. Nothing was erased.")
                }
            }
        }
    }

    private fun cableMeters(args: JSONObject, data: CalcData): JSONObject {
        val given = unit(args)
        val profile = if (args.has("brand")) CableWeight.find(cables(data), args.optString("brand"), args.optString("model").ifBlank { null })
            ?: throw ToolFailure("UNKNOWN_CABLE", "No saved cable «${args.optString("brand").take(40)}» (see calc_cable_profiles).") else null
        val unit = given ?: profile?.unit ?: WeightUnit.LB
        // The saved weight per metre, in the unit of the weight given.
        val perMeter = profile?.let { it.perMeter * it.unit.kg / unit.kg }
            ?: if (args.has("per_meter")) n(args, "per_meter").toDouble() else throw bad("brand or per_meter is required.")
        val tare = if (args.has("tare")) n(args, "tare").toDouble() else 0.0
        val weight = n(args, "weight").toDouble()
        val meters = cable { CableWeight.meters(weight, tare, perMeter) }
        return JSONObject().put("meters", fmt(meters)).put("weight", fmt(weight)).put("tare", fmt(tare)).put("unit", unit.key)
            .put("per_meter", fmt(perMeter, 6)).put("cable", profile?.let(::profileJson) ?: JSONObject.NULL)
    }

    /**
     * The saved cables as they leave: a name is text the person wrote, so its codes and accounts go hidden, and it is looked
     * for as it leaves. Numbers and calculations are not hidden: they are what the calculator is for.
     */
    private fun cables(data: CalcData) = data.cableProfiles().map { it.copy(brand = Secrets.mask(it.brand), model = Secrets.mask(it.model)) }

    private fun profileJson(p: CableProfile) = JSONObject().put("brand", p.brand).put("model", p.model)
        .put("per_meter", fmt(p.perMeter, 6)).put("unit", p.unit.key)
    private fun fmt(x: Double, decimals: Int = 2) = VoltageDrop.format(x, decimals, comma = false)
    private fun unit(args: JSONObject): WeightUnit? = if (!args.has("unit")) null
        else WeightUnit.of(args.optString("unit")) ?: throw bad("unit is lb or kg.")
    private inline fun <T> cable(block: () -> T): T = try { block() } catch (e: CalcError) { throw ToolFailure(e.code, e.message ?: e.code) }

    private const val ALLOWED = "+-−*×/÷%^!√().,πe sincotalgq⁻¹E"

    private fun solve(expression: String, angle: Angle = Angle.DEG): JSONObject = try {
        JSONObject().put("expression", expression).put("result", Calculator.format(Calculator.evaluate(expression, angle)))
    } catch (e: CalcError) { throw ToolFailure(e.code, e.message ?: e.code) }
    private val LOCALE = Regex("^[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8}){0,2}$")

    private fun bad(message: String) = ToolFailure("INVALID_ARGUMENT", message)

    /** A number given as JSON number or string; anything else is refused (it never reaches the parser as text). */
    private fun n(args: JSONObject, key: String): String = number(args.opt(key)) ?: throw bad("$key must be a number.")
    private fun number(value: Any?): String? = when (value) {
        is Number -> BigDecimal(value.toString()).toPlainString()
        is String -> value.trim().replace(',', '.').takeIf(NUMBER::matches)
        else -> null
    }?.takeIf(NUMBER::matches)
    private fun list(args: JSONObject): List<String> {
        val array = args.optJSONArray("numbers") ?: throw bad("numbers must be a list of 2 to 50 numbers.")
        if (array.length() !in 2..50) throw bad("numbers must be a list of 2 to 50 numbers.")
        return (0 until array.length()).map { number(array.opt(it)) ?: throw bad("numbers must be a list of 2 to 50 numbers.") }
    }
    private fun wrap(x: String) = if (x.startsWith("-")) "($x)" else x
    private fun code(args: JSONObject, key: String) = args.optString(key).trim().uppercase().takeIf { Regex("^[A-Z]{3}$").matches(it) }
        ?: throw bad("$key must be a 3-letter currency code.")
}
