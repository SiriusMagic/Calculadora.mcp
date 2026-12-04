package com.zirakusa.calculadora.mcp

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.zirakusa.calculadora.BuildConfig
import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.data.PrefsHistory
import com.zirakusa.calculadora.data.RatesSource
import com.zirakusa.calculadora.engine.Rates
import com.zirakusa.calculadora.ui.CalculatorState

/**
 * Menú › Modo MCP, as in Stone 1.7.36: «Activar MCP» serves the user's tokens (LLM or Hub) through the relay;
 * «Redireccionar a Hub» serves only Arka's own token (the hub decides who may do what) and the user's tokens wait;
 * «Permitir MCP local» lets Lucía (Gateway Hub's voice) run the tools on the phone, without internet. Arka's «Activar MCP»
 * turns «Redireccionar a Hub» on or off through [HubLinkProvider]. All off by default; runs while the app is alive.
 */
object McpMode {
    var enabled by mutableStateOf(false); private set
    var hubRedirect by mutableStateOf(false); private set
    var localMcp by mutableStateOf(false); private set
    var tokens by mutableStateOf(emptyList<Token>()); private set
    var state by mutableStateOf(RelayLink.State.OFFLINE); private set
    /** The calculator on screen (set by the activity), so calc_type writes where the user sees it. */
    var screen: CalculatorState? = null

    private var prefs: android.content.SharedPreferences? = null
    private var link: RelayLink? = null
    private var device = ""
    private var relaySecret = ""
    /** Arka's (Gateway Hub's) token: full access, never expires, never listed. Same secret since 0.4, so the hub link holds. */
    private var arka = Token("")
    internal var relayUrl: String = BuildConfig.RELAY_URL
    /** Whether the relay runs: switched on by the user or managed by the hub. */
    val active get() = enabled || hubRedirect

    fun load(context: Context) {
        if (prefs != null) return
        val app = context.applicationContext
        val p = app.getSharedPreferences("mcp", Context.MODE_PRIVATE)
        prefs = p
        enabled = p.getBoolean("enabled", false); hubRedirect = p.getBoolean("redirect", false); localMcp = p.getBoolean("local", false)
        val stored = SecretBox.open(p.getString("tokens", "") ?: "")
        // Before 0.6 the hub's token lived in the list; 0.6 kept it alone as «arka».
        val arkaSecret = SecretBox.open(p.getString("arka", "") ?: "").ifBlank {
            (Legacy.redirectSecret(stored) ?: Token.secret()).also { p.edit { putString("arka", SecretBox.seal(it)) } }
        }
        arka = Token("arka", "Gateway Hub", arkaSecret, Access.WRITE, Kind.REDIRECT, "Redireccionar a Hub")
        tokens = Token.parse(stored.ifBlank { "[]" })
        device = p.getString("device", null) ?: Token.id().repeat(2).also { p.edit { putString("device", it) } }
        relaySecret = SecretBox.open(p.getString("relay", "") ?: "").ifBlank {
            Token.secret().also { p.edit { putString("relay", SecretBox.seal(it)) } }
        }
        data = AppData(app)
        apply()
    }

    fun enable(on: Boolean) { enabled = on; prefs?.edit { putBoolean("enabled", on) }; apply() }
    fun redirect(on: Boolean) { hubRedirect = on; prefs?.edit { putBoolean("redirect", on) }; apply() }
    fun allowLocal(on: Boolean) { localMcp = on; prefs?.edit { putBoolean("local", on) } }

    fun create(name: String, access: Access, kind: Kind, usage: String, days: Int): Token {
        val now = System.currentTimeMillis()
        return Token(Token.id(), name.trim().take(40).ifEmpty { "Agente ${tokens.size + 1}" }, Token.secret(), access, kind,
            usage.trim().take(Token.USAGE_MAX), now, if (days > 0) now + days * 86_400_000L else 0).also { save(tokens + it) }
    }
    fun setPaused(id: String, paused: Boolean) = save(tokens.map { if (it.id == id) it.copy(paused = paused) else it })
    fun revoke(id: String) = save(tokens.filterNot { it.id == id })

    /** What the relay accepts now: only Arka's token while redirecting, else the user's. */
    fun served(): List<Token> = if (hubRedirect) listOf(arka) else tokens
    fun linkFor(secret: String) = "${relayUrl.trimEnd('/')}/d/$device/mcp?token=$secret"
    fun hubLink() = linkFor(arka.secret)

    private fun save(list: List<Token>) { tokens = list; prefs?.edit { putString("tokens", SecretBox.seal(Token.serialize(list))) } }

    private var data: CalcData? = null

    /**
     * One JSON-RPC request from Lucía on this phone, through the same handler and rules as the relay, with Arka's token.
     * Only with «Permitir MCP local» or «Redireccionar a Hub» on; null otherwise or before [load].
     */
    fun local(body: String): String? {
        val d = data ?: return null
        if (!localMcp && !hubRedirect) return null
        return kotlinx.coroutines.runBlocking {
            McpHandler({ listOf(arka) }, d, BuildConfig.VERSION_NAME).handle("POST", "/mcp", mapOf("Authorization" to "Bearer ${arka.secret}"), emptyMap(), body).body
        }
    }

    private fun apply() {
        val d = data ?: return
        if (active && relayUrl.isNotBlank()) {
            if (link == null) link = RelayLink(relayUrl, device, relaySecret,
                McpHandler(::served, d, BuildConfig.VERSION_NAME, onUsed = ::touch)) { state = it }.also { it.start() }
        } else { link?.stop(); link = null; state = RelayLink.State.OFFLINE }
    }

    private fun touch(token: Token) {
        val now = System.currentTimeMillis()
        if (token.kind != Kind.REDIRECT && now - token.lastUsedAt > 60_000) save(tokens.map { if (it.id == token.id) it.copy(lastUsedAt = now) else it })
    }

    /** The real calculator: its history, the saved exchange rates and the screen. */
    private class AppData(private val context: Context) : CalcData {
        private val history = PrefsHistory(context)
        private val rates = RatesSource(context)
        private val cables = com.zirakusa.calculadora.data.PrefsCableStore(context)
        override fun history(): List<Entry> = history.read()
        override fun clearHistory() { history.write(emptyList()); screen?.let { s -> android.os.Handler(context.mainLooper).post { s.reloadHistory() } } }
        override suspend fun rates(fresh: Boolean): Rates? {
            val saved = rates.cached()
            if (fresh && (saved == null || System.currentTimeMillis() / 1000 - saved.updatedAt > 86_400)) rates.refresh().getOrNull()?.let { return it }
            return saved
        }
        override fun type(expression: String, equals: Boolean): String? {
            val result = java.util.concurrent.FutureTask { (screen ?: CalculatorState(history)).typeFromAi(expression, equals) }
            android.os.Handler(context.mainLooper).post(result) // the screen's state lives on the main thread
            return result.get(5, java.util.concurrent.TimeUnit.SECONDS)
        }
        override fun cableProfiles() = cables.profiles()
        override fun saveCableProfile(profile: com.zirakusa.calculadora.engine.CableProfile) =
            cables.saveProfiles(com.zirakusa.calculadora.engine.CableWeight.upsert(cables.profiles(), profile))
        override fun cableHistory() = cables.history()
    }
}
