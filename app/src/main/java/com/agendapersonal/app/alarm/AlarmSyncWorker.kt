package com.agendapersonal.app.alarm

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.agendapersonal.app.data.local.AgendaDatabase

class AlarmSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val dao = AgendaDatabase.getInstance(applicationContext).agendaDao()
            val scheduler = AlarmScheduler(applicationContext)
            dao.getAllActiveAlarms()
                .filter { !it.isCompleted && (it.nextAlarmAtMillis ?: 0L) > System.currentTimeMillis() }
                .forEach { scheduler.scheduleAlarm(it) }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
