package com.zirakusa.calculadora

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import com.zirakusa.calculadora.data.Entry
import com.zirakusa.calculadora.data.PrefsHistory
import com.zirakusa.calculadora.mcp.ClearAsk
import com.zirakusa.calculadora.mcp.ClearHistoryReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** calc_history_clear asks on the phone: the notification erases nothing; its «Borrar todo» does. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es")
class ClearAskTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Test fun theNotificationAsksAndOnlyTheTapErases() {
        val history = PrefsHistory(context)
        history.write(listOf(Entry("1+1", "2", 0)))
        assertTrue(ClearAsk.post(context))
        val posted = shadowOf(manager).getNotification(ClearAsk.NOTIFICATION)
        assertEquals("¿Borrar el historial?", posted.extras.getString("android.title"))
        assertEquals("Borrar todo", posted.actions.single().title.toString())
        assertEquals(1, history.read().size)                     // asking erased nothing
        ClearHistoryReceiver().onReceive(context, Intent("otra.accion"))
        assertEquals(1, history.read().size)                     // only its own action counts
        ClearHistoryReceiver().onReceive(context, Intent(ClearAsk.ACTION))
        assertTrue(history.read().isEmpty())
        assertEquals(0, shadowOf(manager).size())
    }

    @Test fun withNotificationsOffItCannotAsk() {
        shadowOf(manager).setNotificationsEnabled(false)
        assertFalse(ClearAsk.post(context))
        assertEquals(0, shadowOf(manager).size())
    }
}
