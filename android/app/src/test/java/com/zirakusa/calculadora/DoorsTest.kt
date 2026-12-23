package com.zirakusa.calculadora

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.zirakusa.calculadora.data.Asked
import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.data.MapValues
import com.zirakusa.calculadora.data.PrefsHistory
import com.zirakusa.calculadora.data.Requests
import com.zirakusa.calculadora.data.Secrets
import com.zirakusa.calculadora.data.SharedValues
import com.zirakusa.calculadora.mcp.Proposals
import com.zirakusa.calculadora.ui.AskDesk
import com.zirakusa.calculadora.ui.AskEnd
import com.zirakusa.familia.hub.HubAsk
import com.zirakusa.familia.hub.HubIpc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Attacks on every door of Calculadora 1.0.1: what the AI asks, other apps' orders and the update. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es-w411dp-h891dp-xhdpi")
class DoorsTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val compose = createAndroidComposeRule<MainActivity>()
    /** The phone as 1.0.0 left it, with the switch on, before the app opens. */
    @get:Rule val rules: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() {
            app.getSharedPreferences("hub_ipc", 0).edit().clear().putBoolean("enabled", true).commit()
            HubIpc.javaClass.getDeclaredField("prefs").apply { isAccessible = true }.set(HubIpc, null)
            SharedValues(app).put("asked_notifications", "1")
            PrefsHistory(app).write(old)
        }
    }).around(compose)
    private val old = listOf(Entry("2+2", "4", 20), Entry("1+1", "2", 10))
    private val history by lazy { PrefsHistory(app) }

    @Before fun start() = shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    private fun told() { compose.waitForIdle(); compose.onNodeWithText("Entendido").performClick(); compose.waitForIdle() }
    private fun order(i: Intent) { compose.runOnUiThread { MainActivity::class.java.getDeclaredMethod("onNewIntent", Intent::class.java).invoke(compose.activity, i) }; compose.waitForIdle() }

    @Test fun theUpdateTurnsItOffAndSaysSo() {
        assertFalse(HubIpc.enabled); assertNotNull(HubIpc.notice); told(); assertNull(HubIpc.notice)
        order(Intent().putExtra(HubAsk.OPEN, true))
        compose.onNodeWithText("Solo tú puedes encenderlo", substring = true).assertExists(); assertFalse(HubIpc.enabled)
    }

    /** 1.0.0 erased with a button in the notification, which any app that reads notifications can press. */
    @Test fun onlyTheTapInsideErasesAndOnlyWhatWasThere() {
        told(); assertEquals(Asked.WAITING, AskNotes.propose(app, Proposals.clear(history.read())))
        val n = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.single()
        assertNull(n.actions); assertFalse(n.extras.toString().contains("2+2")); assertFalse(n.extras.toString().contains("borrar"))
        val opens = shadowOf(n.contentIntent).savedIntent
        assertEquals(MainActivity::class.java.name, opens.component!!.className); assertEquals(setOf(MainActivity.ASK), opens.extras!!.keySet())
        // Orders from other apps: nothing answers, and an old one from the recent apps shows nothing.
        val id = opens.getStringExtra(MainActivity.ASK)!!
        for (i in listOf(Intent(), Intent("com.zirakusa.calculadora.action.CLEAR_HISTORY"), Intent().putExtra(MainActivity.ASK, "x"),
            Intent().putExtra(MainActivity.ASK, id).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY))) { order(i); compose.onNodeWithText("Confirmar").assertDoesNotExist() }
        order(Intent(opens).putExtra("confirm", true)); assertEquals(old, history.read())
        compose.onNodeWithText("Arka pide borrar estos cálculos del historial (2)", substring = true).assertIsDisplayed(); compose.onNode(hasText("2+2 = 4") and hasAnyAncestor(isDialog())).assertIsDisplayed()
        val later = Entry("7×8", "56", 30); history.write(listOf(later) + old)
        compose.onNodeWithText("Confirmar").performClick(); compose.waitForIdle()
        assertEquals(listOf(later), history.read()); assertTrue(Requests(SharedValues(app)).pending().isEmpty())
    }

    @Test fun oldOddAndTooManyRequestsDoNothing() {
        val kv = MapValues(); val ends = mutableListOf<AskEnd>(); val desk = AskDesk(kv) { Proposals.still(it, history.read()) }.apply { onEnd = { ends += it } }
        val ask = Requests(kv).add(Proposals.clear(old))!!; desk.review(ask.id); val seen = desk.shown!!
        history.write(old.take(1)); desk.decide(seen, true) { Proposals.apply(it, history) }; assertEquals(listOf(AskEnd.CHANGED), ends); assertEquals(1, history.read().size)
        for (odd in listOf(ask.copy(kind = "calc_cable_clear"), ask.copy(args = "{}"), ask.copy(args = "roto"))) assertFalse(Proposals.apply(odd, history)); assertEquals(1, history.read().size)
        val r = Requests(kv); for (i in 1..Requests.PENDING) assertNotNull(r.add(ask.copy(args = "$i"))); assertNull(r.add(ask.copy(args = "x")))
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS); assertEquals(Asked.SILENT, AskNotes.propose(app, Proposals.clear(old)))
    }

    /** The names of cables leave without keys; usual ones whole. */
    @Test fun cableNamesLeaveWithoutKeys() {
        assertFalse("48392017" in Secrets.mask("Bodega clave 48392017"))
        for (n in listOf("Incablable", "12 AWG", "Cobrex", "THHN 2/0", "N°10 rojo", "3x14 AWG")) assertEquals(n, Secrets.mask(n))
    }
}
