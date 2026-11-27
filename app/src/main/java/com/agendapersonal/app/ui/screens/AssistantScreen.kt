package com.agendapersonal.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.agendapersonal.app.ui.theme.SlateElevated
import com.agendapersonal.app.ui.theme.SlateSurface
import com.agendapersonal.app.ui.theme.TextSecondary
import com.agendapersonal.app.ui.theme.WarmGold
import com.agendapersonal.app.ui.viewmodel.AssistantViewModel

@Composable
fun AssistantScreen(viewModel: AssistantViewModel) {
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val speech by viewModel.speechState.collectAsState()
    var input by remember { mutableStateOf("") }

    val quickExamples = listOf(
        "Agrega una actividad para mañana a las nueve de la mañana",
        "Guarda un apunte titulado Mis ideas cinematográficas",
        "¿Qué actividades tengo pendientes esta semana?",
        "Prepárame una lección sobre filosofía griega"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (messages.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(onClick = { viewModel.clearChat() }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                    Text(" Limpiar chat")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        "Prueba una orden por texto o voz:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                items(quickExamples) { example ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SlateSurface),
                        onClick = { viewModel.sendMessage(example) }
                    ) {
                        Text(
                            text = example,
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (msg.role == "user") SlateElevated else SlateSurface
                        )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Text(msg.text, style = MaterialTheme.typography.bodyLarge)
                            msg.actionApplied?.let {
                                Text(it, style = MaterialTheme.typography.labelMedium, color = WarmGold)
                            }
                            if (msg.role == "assistant") {
                                IconButton(onClick = { viewModel.speakMessage(msg.text) }) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = "Escuchar", tint = WarmGold)
                                }
                            }
                        }
                    }
                }
            }
            if (isLoading) {
                item { CircularProgressIndicator(color = WarmGold) }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(if (speech.isListening) "Escuchando..." else "Escribe una consulta...") },
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                if (speech.isListening) viewModel.stopVoiceInput()
                else viewModel.startVoiceInput()
            }) {
                Icon(
                    if (speech.isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = "Hablar",
                    tint = WarmGold
                )
            }
            IconButton(
                enabled = input.isNotBlank() && !isLoading,
                onClick = {
                    val msg = input
                    input = ""
                    viewModel.sendMessage(msg)
                }
            ) {
                Icon(Icons.Rounded.Send, contentDescription = "Enviar", tint = WarmGold)
            }
        }
    }
}
