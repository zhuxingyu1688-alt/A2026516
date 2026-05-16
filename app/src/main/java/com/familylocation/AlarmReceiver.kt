package com.familylocation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!Prefs.isEnabled(context)) {
            Prefs.setLastWake(context, "${Prefs.nowText()}：闹钟唤醒，但自动发送已关闭，未定位")
            return
        }

        val target = intent.getLongExtra(AlarmScheduler.EXTRA_TARGET_TIME, 0L)
        if (target <= 0L) {
            Prefs.setLastWake(context, "${Prefs.nowText()}：旧闹钟被唤醒，已跳过并重新安排，未定位")
            AlarmScheduler.schedule(context)
            return
        }

        val serviceIntent = Intent(context, LocationService::class.java).apply {
            action = LocationService.ACTION_SCHEDULED
            putExtra(AlarmScheduler.EXTRA_TARGET_TIME, target)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }

        AlarmScheduler.rescheduleForTomorrow(context)
    }
}
