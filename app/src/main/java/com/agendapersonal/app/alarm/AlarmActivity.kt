package com.agendapersonal.app.alarm

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.agendapersonal.app.data.local.AgendaDatabase
import com.agendapersonal.app.data.model.AgendaItemEntity
import com.agendapersonal.app.ui.theme.AgendaPersonalTheme

class AlarmActivity : ComponentActivity() {
    private var activeItemId by mutableLongStateOf(-1L)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        activeItemId = intent.getLongExtra(AlarmScheduler.EXTRA_ITEM_ID, -1L)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        activeItemId = intent.getLongExtra(AlarmScheduler.EXTRA_ITEM_ID, -1L)

        setContent {
            AgendaPersonalTheme {
                val itemId = activeItemId
                var item by remember(itemId) { mutableStateOf<AgendaItemEntity?>(null) }

                LaunchedEffect(itemId) {
                    if (itemId > 0L) {
                        item = AgendaDatabase.getInstance(this@AlarmActivity).agendaDao().getById(itemId)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0B0E14))
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = Color(0xFFD4A359),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = item?.title ?: "Alarma de Agenda Personal",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFECEEF2),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = item?.description?.ifBlank { "Es hora de tu compromiso programado." }
                            ?: "Es hora de tu compromiso programado.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF9CA3AF),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    val snoozeCount = item?.snoozeCount ?: 0
                    val canSnooze = snoozeCount < AlarmScheduler.MAX_SNOOZES
                    Text(
                        text = if (canSnooze) {
                            "Posposiciones utilizadas: $snoozeCount de ${AlarmScheduler.MAX_SNOOZES}"
                        } else {
                            "Límite de 3 posposiciones alcanzado. Solo puedes desactivar esta alarma."
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFD4A359),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(40.dp))

                    if (canSnooze && item != null) {
                        OutlinedButton(
                            onClick = {
                                sendBroadcast(
                                    Intent(this@AlarmActivity, AlarmActionReceiver::class.java).apply {
                                        action = AlarmActionReceiver.ACTION_SNOOZE
                                        putExtra(AlarmScheduler.EXTRA_ITEM_ID, itemId)
                                    }
                                )
                                finish()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                        ) {
                            Text("Posponer 5 minutos")
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    Button(
                        onClick = {
                            sendBroadcast(
                                Intent(this@AlarmActivity, AlarmActionReceiver::class.java).apply {
                                    action = AlarmActionReceiver.ACTION_DISMISS
                                    putExtra(AlarmScheduler.EXTRA_ITEM_ID, itemId)
                                }
                            )
                            finish()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD4A359),
                            contentColor = Color(0xFF0B0E14)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text(
                            text = "Desactivar y finalizar registro",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
