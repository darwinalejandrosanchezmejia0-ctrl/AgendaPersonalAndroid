package com.agendapersonal.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.agendapersonal.app.data.local.AgendaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = AgendaDatabase.getInstance(context).agendaDao()
                    val scheduler = AlarmScheduler(context)
                    val activeAlarms = dao.getAllActiveAlarms()
                    activeAlarms.forEach { item ->
                        if (!item.isCompleted) {
                            scheduler.scheduleAlarm(item, triggerMissedAfterBoot = true)
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
