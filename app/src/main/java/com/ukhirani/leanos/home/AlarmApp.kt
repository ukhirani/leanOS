package com.ukhirani.leanos.home

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import com.ukhirani.leanos.platform.NextAlarm

/** Opens the alarm app: the next alarm's own intent if it set one, else the system alarm list. */
fun Context.openAlarmApp(alarm: NextAlarm?) {
    try {
        val pending = alarm?.showIntent ?: return startFirstAvailable(Intent(AlarmClock.ACTION_SHOW_ALARMS))
        pending.sendFromForeground(this)
    } catch (_: PendingIntent.CanceledException) {
        startFirstAvailable(Intent(AlarmClock.ACTION_SHOW_ALARMS))
    }
}
