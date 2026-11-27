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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.agendapersonal.app.data.model.DevotionalEntity
import com.agendapersonal.app.ui.theme.SlateSurface
import com.agendapersonal.app.ui.theme.TextSecondary
import com.agendapersonal.app.ui.theme.WarmGold
import com.agendapersonal.app.ui.viewmodel.DevotionalViewModel

@Composable
fun DevotionalScreen(viewModel: DevotionalViewModel) {
    val saved by viewModel.saved.collectAsState()
    val study by viewModel.currentStudy.collectAsState()
    val currentPassages by viewModel.currentPassages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    var passages by remember { mutableStateOf("") }
    var deleteCandidate by remember { mutableStateOf<DevotionalEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = passages,
                onValueChange = { passages = it },
                label = { Text("Pasajes bíblicos (ej. Salmo 23, Juan 15:1-8)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                enabled = passages.isNotBlank() && !isLoading,
                onClick = { viewModel.generateStudy(passages) },
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Text("Generar estudio bíblico")
            }
        }

        if (isLoading) {
            item { CircularProgressIndicator(color = WarmGold) }
        }
        error?.let { err ->
            item { Text(err, color = MaterialTheme.colorScheme.error) }
        }

        study?.let { s ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = SlateSurface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (currentPassages.isNotBlank()) {
                                    Text(currentPassages, style = MaterialTheme.typography.labelMedium, color = WarmGold)
                                }
                                Text(s.centralTheme, style = MaterialTheme.typography.titleMedium, color = WarmGold)
                            }
                            IconButton(onClick = { viewModel.speakStudy(s) }) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = "Escuchar", tint = WarmGold)
                            }
                            IconButton(onClick = { viewModel.closeStudy() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cerrar estudio", tint = TextSecondary)
                            }
                        }
                        Text("Contexto histórico: ${s.historicalContext}")
                        Text("Contexto literario: ${s.literaryContext}")
                        s.passageExplanations.forEach { p ->
                            Text("${p.reference}: ${p.explanation}")
                        }
                        Text("Interpretación: ${s.interpretation}")
                        Text("Relación entre los textos: ${s.crossReferencesRelation}")
                        if (s.spiritualTeachings.isNotEmpty()) {
                            Text("Enseñanzas espirituales", color = WarmGold)
                            s.spiritualTeachings.forEach { Text("• $it") }
                        }
                        Text("Aplicación práctica: ${s.practicalApplication}")
                        if (s.reflectionQuestions.isNotEmpty()) {
                            Text("Preguntas de reflexión", color = WarmGold)
                            s.reflectionQuestions.forEachIndexed { idx, q -> Text("${idx + 1}. $q") }
                        }
                        Text("Conclusión: ${s.conclusion}")
                        Text("Oración final: ${s.closingPrayer}", color = WarmGold)
                    }
                }
            }
        }

        if (saved.isNotEmpty()) {
            item { Text("Estudios guardados", style = MaterialTheme.typography.titleMedium) }
            items(saved, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    onClick = { viewModel.openSaved(item) }
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.passages, color = WarmGold)
                            Text(item.centralTheme, color = TextSecondary)
                        }
                        IconButton(onClick = { deleteCandidate = item }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar")
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Eliminar estudio devocional") },
            text = { Text("¿Deseas eliminar el estudio de \"${target.passages}\"?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteSaved(target.id)
                    deleteCandidate = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancelar") }
            }
        )
    }
}
