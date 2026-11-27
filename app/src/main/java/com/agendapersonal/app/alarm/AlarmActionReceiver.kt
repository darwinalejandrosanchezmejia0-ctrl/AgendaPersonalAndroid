package com.agendapersonal.app.alarm

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.agendapersonal.app.data.local.AgendaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val itemId = intent.getLongExtra(AlarmScheduler.EXTRA_ITEM_ID, -1L)
        if (itemId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ActiveAlarmMedia.stop(context)
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(itemId.toInt())

                val db = AgendaDatabase.getInstance(context)
                val dao = db.agendaDao()
                val scheduler = AlarmScheduler(context)
                val item = dao.getById(itemId) ?: return@launch

                when (intent.action) {
                    ACTION_SNOOZE -> {
                        when (val outcome = AlarmPolicy.applySnooze(item, System.currentTimeMillis())) {
                            is AlarmActionOutcome.Snoozed -> {
                                dao.update(outcome.updatedItem)
                                scheduler.scheduleAlarm(outcome.updatedItem)
                            }
                            is AlarmActionOutcome.MaxSnoozesReached -> Unit
                            is AlarmActionOutcome.DismissedAndDeleted -> Unit
                        }
                    }
                    ACTION_DISMISS -> {
                        // Mandatory rule: dismissing the alarm deletes the associated activity or event
                        val outcome = AlarmPolicy.applyDismiss(item)
                        if (outcome is AlarmActionOutcome.DismissedAndDeleted) {
                            scheduler.cancelAlarm(outcome.deletedItemId)
                            dao.deleteById(outcome.deletedItemId)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SNOOZE = "com.agendapersonal.app.ACTION_SNOOZE"
        const val ACTION_DISMISS = "com.agendapersonal.app.ACTION_DISMISS"
    }
}
