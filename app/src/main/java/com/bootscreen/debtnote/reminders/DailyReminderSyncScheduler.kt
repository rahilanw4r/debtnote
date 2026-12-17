package com.bootscreen.debtnote.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object DailyReminderSyncScheduler {
    private const val REQUEST_CODE = 8801
    private const val INTERVAL_MILLIS = AlarmManager.INTERVAL_DAY
    const val ACTION_DAILY_SYNC = "com.bootscreen.debtnote.action.DAILY_REMINDER_SYNC"

    fun schedule(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val intent = Intent(context, ReminderSyncReceiver::class.java).setAction(ACTION_DAILY_SYNC)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + INTERVAL_MILLIS,
            INTERVAL_MILLIS,
            pendingIntent
        )
    }

    fun cancel(context: Context) {
        val intent = Intent(context, ReminderSyncReceiver::class.java).setAction(ACTION_DAILY_SYNC)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent)
        pendingIntent.cancel()
    }
}
