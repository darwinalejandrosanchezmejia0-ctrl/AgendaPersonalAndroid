package com.agendapersonal.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.agendapersonal.app.data.model.BookGenre
import com.agendapersonal.app.data.model.SavedBookEntity
import com.agendapersonal.app.ui.theme.SlateSurface
import com.agendapersonal.app.ui.theme.TextSecondary
import com.agendapersonal.app.ui.theme.WarmGold
import com.agendapersonal.app.ui.viewmodel.LibraryViewModel

@Composable
fun LibraryScreen(viewModel: LibraryViewModel) {
    val results by viewModel.results.collectAsState()
    val savedBooks by viewModel.savedBooks.collectAsState()
    val selected by viewModel.selectedContent.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    var query by remember { mutableStateOf("") }
    var activeGenre by remember { mutableStateOf(BookGenre.LITERATURA_CLASICA) }
    var deleteCandidate by remember { mutableStateOf<SavedBookEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BookGenre.entries.forEach { genre ->
                    FilterChip(
                        selected = activeGenre == genre,
                        onClick = { activeGenre = genre },
                        label = { Text(genre.displayName) }
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Buscar por título o autor") },
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { viewModel.search(query, activeGenre) }) { Text("Buscar") }
            }
        }

        if (isLoading) {
            item { CircularProgressIndicator(color = WarmGold) }
        }
        error?.let { err ->
            item { Text(err, color = MaterialTheme.colorScheme.error) }
        }

        selected?.let { content ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = SlateSurface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(content.title, style = MaterialTheme.typography.titleMedium, color = WarmGold)
                                Text(content.author, color = TextSecondary)
                            }
                            IconButton(onClick = { viewModel.speakBook(content) }) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = "Escuchar", tint = WarmGold)
                            }
                            IconButton(onClick = { viewModel.closeBook() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cerrar lectura", tint = TextSecondary)
                            }
                        }
                        content.notice?.let { Text(it, color = TextSecondary) }
                        content.fullText?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                        content.presentation?.let { Text("1. Presentación: $it") }
                        content.historicalContext?.let { Text("2. Contexto histórico y literario: $it") }
                        if (content.chapterSummaries.isNotEmpty()) {
                            Text("3. Resumen por capítulos", color = WarmGold)
                            content.chapterSummaries.forEach { Text("• $it") }
                        }
                        content.mainPlot?.let { Text("4. Argumento principal: $it") }
                        if (content.characters.isNotEmpty()) {
                            Text("5. Personajes", color = WarmGold)
                            content.characters.forEach { Text("• $it") }
                        }
                        if (content.keyIdeas.isNotEmpty()) {
                            Text("6. Ideas fundamentales", color = WarmGold)
                            content.keyIdeas.forEach { Text("• $it") }
                        }
                        if (content.themesAndSymbols.isNotEmpty()) {
                            Text("7. Temas y símbolos", color = WarmGold)
                            content.themesAndSymbols.forEach { Text("• $it") }
                        }
                        content.criticalAnalysis?.let { Text("8. Análisis crítico: $it") }
                        content.lessonsAndConclusions?.let { Text("9. Enseñanzas y conclusiones: $it") }
                    }
                }
            }
        }

        items(results) { book ->
            Card(colors = CardDefaults.cardColors(containerColor = SlateSurface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(book.title, style = MaterialTheme.typography.titleMedium)
                    Text("${book.author} · ${book.genre} · ${book.year}", color = TextSecondary)
                    Text(book.synopsis, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (book.isPublicDomain) {
                            OutlinedButton(onClick = { viewModel.openBook(book, activeGenre, "FULL_BOOK") }) {
                                Text("Libro completo")
                            }
                        }
                        Button(onClick = { viewModel.openBook(book, activeGenre, "DETAILED_SUMMARY") }) {
                            Text("Resumen detallado")
                        }
                    }
                }
            }
        }

        if (savedBooks.isNotEmpty()) {
            item { Text("Libros guardados sin conexión", style = MaterialTheme.typography.titleMedium) }
            items(savedBooks, key = { it.id }) { saved ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    onClick = { viewModel.openSavedBook(saved) }
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(saved.title, style = MaterialTheme.typography.titleSmall)
                            Text("${saved.author} · ${saved.mode}", color = TextSecondary)
                        }
                        IconButton(onClick = { deleteCandidate = saved }) {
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
            title = { Text("Eliminar libro guardado") },
            text = { Text("¿Eliminar \"${target.title}\" de la biblioteca sin conexión?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteSavedBook(target.id)
                    deleteCandidate = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancelar") }
            }
        )
    }
}
