package com.glasstall.clock

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Redraws the widget at the start of each minute.
 * Uses a non-wakeup alarm, so it never wakes a sleeping phone.
 */
object ClockTicker {

    const val ACTION_TICK = "com.glasstall.clock.action.TICK"

    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val now = System.currentTimeMillis()
        val nextMinute = now - now % 60_000L + 60_000L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarms.canScheduleExactAlarms()) {
            alarms.set(AlarmManager.RTC, nextMinute, tickIntent(context))
        } else {
            alarms.setExact(AlarmManager.RTC, nextMinute, tickIntent(context))
        }
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(tickIntent(context))
    }

    private fun tickIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ClockWidgetProvider::class.java).setAction(ACTION_TICK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
