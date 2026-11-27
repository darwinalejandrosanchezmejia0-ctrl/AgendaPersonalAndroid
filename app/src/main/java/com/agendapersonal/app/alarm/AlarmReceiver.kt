package com.agendapersonal.app.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.agendapersonal.app.AgendaPersonalApp
import com.agendapersonal.app.data.local.AgendaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object ActiveAlarmMedia {
    private var ringtone: Ringtone? = null
    @Volatile
    private var activeItemId: Long = -1L

    fun start(context: Context, itemId: Long) {
        stop(context)
        activeItemId = itemId
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        ringtone = RingtoneManager.getRingtone(context.applicationContext, uri)?.apply {
            audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                isLooping = true
            }
            play()
        }
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0))
    }

    fun stopIfActive(context: Context, itemId: Long) {
        if (activeItemId == itemId) {
            stop(context)
        }
    }

    fun stop(context: Context) {
        activeItemId = -1L
        runCatching { ringtone?.stop() }
        ringtone = null
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.cancel()
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val itemId = intent.getLongExtra(AlarmScheduler.EXTRA_ITEM_ID, -1L)
        if (itemId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AgendaDatabase.getInstance(context)
                val item = db.agendaDao().getById(itemId) ?: return@launch
                if (!item.alarmEnabled || item.isCompleted) return@launch

                ActiveAlarmMedia.start(context, item.id)

                val fullScreenIntent = Intent(context, AlarmActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(AlarmScheduler.EXTRA_ITEM_ID, item.id)
                }
                val fullScreenPending = PendingIntent.getActivity(
                    context,
                    item.id.toInt() + 200_000,
                    fullScreenIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val dismissIntent = Intent(context, AlarmActionReceiver::class.java).apply {
                    action = AlarmActionReceiver.ACTION_DISMISS
                    putExtra(AlarmScheduler.EXTRA_ITEM_ID, item.id)
                }
                val dismissPending = PendingIntent.getBroadcast(
                    context,
                    item.id.toInt() + 300_000,
                    dismissIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val builder = NotificationCompat.Builder(context, AgendaPersonalApp.ALARM_CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle("Alarma: ${item.title}")
                    .setContentText(
                        if (item.snoozeCount >= AlarmScheduler.MAX_SNOOZES) {
                            "Última alerta (3/3 posposiciones usadas). Desactiva para completar."
                        } else {
                            item.description.ifBlank { "Actividad programada en Agenda Personal" }
                        }
                    )
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setOngoing(true)
                    .setAutoCancel(false)
                    .setContentIntent(fullScreenPending)
                    .setFullScreenIntent(fullScreenPending, true)
                    .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Desactivar", dismissPending)

                if (item.snoozeCount < AlarmScheduler.MAX_SNOOZES) {
                    val snoozeIntent = Intent(context, AlarmActionReceiver::class.java).apply {
                        action = AlarmActionReceiver.ACTION_SNOOZE
                        putExtra(AlarmScheduler.EXTRA_ITEM_ID, item.id)
                    }
                    val snoozePending = PendingIntent.getBroadcast(
                        context,
                        item.id.toInt() + 400_000,
                        snoozeIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    builder.addAction(
                        android.R.drawable.ic_popup_reminder,
                        "Posponer 5 min (${item.snoozeCount}/${AlarmScheduler.MAX_SNOOZES})",
                        snoozePending
                    )
                }

                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(item.id.toInt(), builder.build())
            } finally {
                pendingResult.finish()
            }
        }
    }
}
