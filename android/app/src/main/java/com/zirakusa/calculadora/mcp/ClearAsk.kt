package com.zirakusa.calculadora.mcp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Handler
import com.zirakusa.calculadora.R
import com.zirakusa.calculadora.data.PrefsHistory

/**
 * calc_history_clear never erases on its own: it posts a notification on the phone with «Borrar todo», and only that
 * tap (the person's) erases the history ([ClearHistoryReceiver]). With notifications off it cannot ask, and says so.
 */
object ClearAsk {
    const val ACTION = "com.zirakusa.calculadora.action.CLEAR_HISTORY"
    const val NOTIFICATION = 4207
    private const val CHANNEL = "arka_requests"

    /** Posts the question; false when the phone does not let the app show notifications. */
    fun post(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return false
        manager.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.arka_requests), NotificationManager.IMPORTANCE_HIGH))
        val confirm = PendingIntent.getBroadcast(context, 0, Intent(context, ClearHistoryReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val action = Notification.Action.Builder(Icon.createWithResource(context, R.drawable.ic_monochrome),
            context.getString(R.string.history_clear), confirm).build()
        manager.notify(NOTIFICATION, Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_monochrome)
            .setContentTitle(context.getString(R.string.settings_history_clear_title))
            .setContentText(context.getString(R.string.history_clear_ask))
            .setStyle(Notification.BigTextStyle().bigText(context.getString(R.string.history_clear_ask)))
            .addAction(action).setAutoCancel(true).build())
        return true
    }
}

/** The «Borrar todo» of [ClearAsk]'s notification: the person agreed, so the history goes (and the screen follows). */
class ClearHistoryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ClearAsk.ACTION) return
        PrefsHistory(context).write(emptyList())
        CalcMcp.screen?.let { s -> Handler(context.mainLooper).post { s.reloadHistory() } }
        context.getSystemService(NotificationManager::class.java).cancel(ClearAsk.NOTIFICATION)
    }
}
