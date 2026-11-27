package com.agendapersonal.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.agendapersonal.app.alarm.AlarmSyncWorker
import com.agendapersonal.app.di.AppContainer
import java.util.concurrent.TimeUnit

class AgendaPersonalApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()
        scheduleAlarmIntegrityWorker()
    }

    private fun createNotificationChannels() {
        val nm = getSystemService(NotificationManager::class.java)
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val channel = NotificationChannel(
            ALARM_CHANNEL_ID,
            "Alarmas de Agenda Personal",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notificaciones de alarmas exactas para actividades y eventos."
            enableVibration(true)
            setSound(
                alarmSound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }
        nm.createNotificationChannel(channel)
    }

    private fun scheduleAlarmIntegrityWorker() {
        val request = PeriodicWorkRequestBuilder<AlarmSyncWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "agenda_alarm_integrity_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    companion object {
        const val ALARM_CHANNEL_ID = "agenda_personal_alarms"
    }
}
