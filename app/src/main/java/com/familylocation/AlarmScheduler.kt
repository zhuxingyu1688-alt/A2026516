package com.familylocation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {
    private const val REQUEST_CODE = 2001
    const val ACTION_DAILY_ALARM = "com.familylocation.ACTION_DAILY_ALARM"
    const val EXTRA_TARGET_TIME = "target_time_ms"

    fun schedule(ctx: Context) {
        val nextTrigger = nextTime(ctx, addDays = 0)
        setAlarm(ctx, nextTrigger)
    }

    fun rescheduleForTomorrow(ctx: Context) {
        val nextTrigger = nextTime(ctx, addDays = 1)
        setAlarm(ctx, nextTrigger)
    }

    fun cancelAll(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pendingIntent(ctx, 0L, withAction = true))
        am.cancel(pendingIntent(ctx, 0L, withAction = false))
        Prefs.setNextTriggerAt(ctx, 0L)
    }

    private fun setAlarm(ctx: Context, triggerAtMs: Long) {
        cancelAll(ctx)
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(ctx, triggerAtMs, withAction = true)
        Prefs.setNextTriggerAt(ctx, triggerAtMs)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            }
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
        }
    }

    private fun pendingIntent(ctx: Context, targetMs: Long, withAction: Boolean): PendingIntent {
        val intent = Intent(ctx, AlarmReceiver::class.java).apply {
            if (withAction) action = ACTION_DAILY_ALARM
            if (targetMs > 0L) putExtra(EXTRA_TARGET_TIME, targetMs)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(ctx, REQUEST_CODE, intent, flags)
    }

    private fun nextTime(ctx: Context, addDays: Int): Long {
        val hour = Prefs.getSendHour(ctx)
        val minute = Prefs.getSendMinute(ctx)
        val cal = Calendar.getInstance().apply {
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            if (addDays > 0) add(Calendar.DAY_OF_YEAR, addDays)
        }
        if (addDays == 0 && cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}
