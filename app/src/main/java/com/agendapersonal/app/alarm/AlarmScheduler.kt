package com.agendapersonal.app.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.agendapersonal.app.data.model.AgendaItemEntity

class AlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAlarm(item: AgendaItemEntity, triggerMissedAfterBoot: Boolean = false) {
        if (!item.alarmEnabled || item.isCompleted) {
            cancelAlarm(item.id)
            return
        }
        val now = System.currentTimeMillis()
        var triggerAt = item.nextAlarmAtMillis ?: item.scheduledAtMillis

        if (triggerAt <= now - 60_000L && item.snoozeCount == 0 && !triggerMissedAfterBoot) {
            return
        }

        // If device was powered off across the scheduled alarm within the last 12h, fire shortly after boot
        if (triggerMissedAfterBoot) {
            val twelveHoursMillis = 12 * 60 * 60 * 1000L
            if (triggerAt < now - twelveHoursMillis) {
                return
            }
            if (triggerAt <= now) {
                triggerAt = now + 3_000L
            }
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_ITEM_ID, item.id)
            putExtra(EXTRA_ITEM_TITLE, item.title)
            putExtra(EXTRA_ITEM_TYPE, item.type.name)
            putExtra(EXTRA_SNOOZE_COUNT, item.snoozeCount)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            item.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            item.id.toInt() + 100_000,
            Intent(context, AlarmActivity::class.java).apply {
                putExtra(EXTRA_ITEM_ID, item.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (canScheduleExactAlarms()) {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAt, showIntent)
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancelAlarm(itemId: Long) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            itemId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(itemId.toInt())
        ActiveAlarmMedia.stopIfActive(context, itemId)
    }

    companion object {
        const val MAX_SNOOZES = 3
        const val SNOOZE_DURATION_MILLIS = 5 * 60 * 1000L
        const val EXTRA_ITEM_ID = "extra_item_id"
        const val EXTRA_ITEM_TITLE = "extra_item_title"
        const val EXTRA_ITEM_TYPE = "extra_item_type"
        const val EXTRA_SNOOZE_COUNT = "extra_snooze_count"
    }
}
