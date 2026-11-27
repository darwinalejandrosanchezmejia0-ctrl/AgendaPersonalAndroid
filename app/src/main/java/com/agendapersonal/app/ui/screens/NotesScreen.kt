package com.agendapersonal.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.agendapersonal.app.data.model.NoteEntity
import com.agendapersonal.app.ui.theme.SlateSurface
import com.agendapersonal.app.ui.theme.TextSecondary
import com.agendapersonal.app.ui.theme.WarmGold
import com.agendapersonal.app.ui.viewmodel.NotesViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotesScreen(viewModel: NotesViewModel) {
    val notes by viewModel.notes.collectAsState()
    val speech by viewModel.speechState.collectAsState()
    var search by remember { mutableStateOf("") }
    var activeId by remember { mutableLongStateOf(0L) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var deleteCandidate by remember { mutableStateOf<NoteEntity?>(null) }
    var skipNextAutoSave by remember { mutableStateOf(false) }

    // Auto-save debounce
    LaunchedEffect(title, content) {
        if (skipNextAutoSave) {
            skipNextAutoSave = false
            return@LaunchedEffect
        }
        if (title.isNotBlank() || content.isNotBlank()) {
            delay(750)
            viewModel.saveNote(activeId, title, content) { savedId ->
                if (activeId == 0L) activeId = savedId
            }
        }
    }

    val filtered = notes.filter {
        search.isBlank() || it.title.contains(search, true) || it.content.contains(search, true)
    }
    val fmt = SimpleDateFormat("dd MMM · HH:mm", Locale("es", "ES"))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Buscar apuntes") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Título del apunte") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            label = { Text(if (speech.isListening) "Escuchando dictado..." else "Contenido (autoguardado)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )
        speech.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (speech.isListening) {
                    viewModel.stopDictation()
                } else {
                    viewModel.startDictation { spoken ->
                        content = if (content.isBlank()) spoken else "$content $spoken"
                    }
                }
            }) {
                Icon(if (speech.isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic, contentDescription = null)
                Text(if (speech.isListening) " Detener" else " Dictar")
            }
            OutlinedButton(onClick = {
                skipNextAutoSave = true
                activeId = 0L
                title = ""
                content = ""
            }) {
                Text("Nuevo apunte")
            }
        }
        Spacer(Modifier.height(4.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { note ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    onClick = {
                        skipNextAutoSave = true
                        activeId = note.id
                        title = note.title
                        content = note.content
                    }
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(note.title, style = MaterialTheme.typography.titleMedium)
                            Text(fmt.format(Date(note.updatedAtMillis)), style = MaterialTheme.typography.bodySmall, color = WarmGold)
                            Text(note.content, maxLines = 2, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        IconButton(onClick = { viewModel.speakNote(note) }) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Leer", tint = WarmGold)
                        }
                        IconButton(onClick = { deleteCandidate = note }) {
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
            title = { Text("Eliminar apunte") },
            text = { Text("¿Deseas eliminar \"${target.title}\"?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteNote(target.id)
                    if (activeId == target.id) {
                        activeId = 0L
                        title = ""
                        content = ""
                    }
                    deleteCandidate = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancelar") }
            }
        )
    }
}
