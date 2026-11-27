package com.agendapersonal.app.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.agendapersonal.app.data.model.CourseEntity
import com.agendapersonal.app.ui.theme.EmeraldStatus
import com.agendapersonal.app.ui.theme.SlateElevated
import com.agendapersonal.app.ui.theme.SlateSurface
import com.agendapersonal.app.ui.theme.TextSecondary
import com.agendapersonal.app.ui.theme.WarmGold
import com.agendapersonal.app.ui.viewmodel.CoursesViewModel

@Composable
fun CoursesScreen(viewModel: CoursesViewModel) {
    val courses by viewModel.courses.collectAsState()
    val explore by viewModel.exploreResult.collectAsState()
    val activeCourse by viewModel.activeCourse.collectAsState()
    val activeLessons by viewModel.activeLessons.collectAsState()
    val activeIndex by viewModel.activeLessonIndex.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    var careerQuery by remember { mutableStateOf("") }
    var selectedCareer by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("") }
    var customTopic by remember { mutableStateOf("") }
    var deleteCandidate by remember { mutableStateOf<CourseEntity?>(null) }

    val selectedOptions = remember(activeCourse?.id, activeIndex) { mutableStateMapOf<Int, Int>() }
    var quizSubmitted by remember(activeCourse?.id, activeIndex) { mutableStateOf(false) }

    val currentLesson = activeLessons.getOrNull(activeIndex)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (courses.isNotEmpty()) {
            item { Text("Tus cursos guardados", style = MaterialTheme.typography.titleMedium) }
            items(courses, key = { it.id }) { c ->
                Card(colors = CardDefaults.cardColors(containerColor = SlateSurface)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${c.careerName} · ${c.completedLessons}/${c.totalLessons} lecciones",
                                color = TextSecondary
                            )
                        }
                        IconButton(onClick = { viewModel.openSavedCourse(c) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Continuar", tint = WarmGold)
                        }
                        IconButton(onClick = { deleteCandidate = c }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Eliminar")
                        }
                    }
                }
            }
        }

        if (isLoading) {
            item { CircularProgressIndicator(color = WarmGold) }
        }
        error?.let { err ->
            item { Text(err, color = MaterialTheme.colorScheme.error) }
        }

        currentLesson?.let { lesson ->
            item {
                val examples = viewModel.decodeExamples(lesson)
                val exercises = viewModel.decodeExercises(lesson)
                val quiz = viewModel.decodeQuiz(lesson)

                Card(colors = CardDefaults.cardColors(containerColor = SlateSurface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                activeCourse?.let { ac ->
                                    Text(ac.title, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                }
                                Text(lesson.topicTitle, style = MaterialTheme.typography.titleMedium, color = WarmGold)
                                lesson.lastScore?.let {
                                    Text("Última calificación: $it%", color = EmeraldStatus, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            IconButton(onClick = { viewModel.speakLesson(lesson) }) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = "Leer lección", tint = WarmGold)
                            }
                            IconButton(onClick = { viewModel.closeActiveCourse() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cerrar lección", tint = TextSecondary)
                            }
                        }

                        if (activeLessons.size > 1) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                activeLessons.forEachIndexed { idx, l ->
                                    val label = if (l.isCompleted) "L${idx + 1} ✓" else "L${idx + 1}"
                                    if (idx == activeIndex) {
                                        Button(onClick = { viewModel.selectLessonIndex(idx) }) {
                                            Text(label)
                                        }
                                    } else {
                                        OutlinedButton(onClick = { viewModel.selectLessonIndex(idx) }) {
                                            Text(label)
                                        }
                                    }
                                }
                            }
                        }

                        Text("Explicación teórica", style = MaterialTheme.typography.titleSmall)
                        Text(lesson.theoryMarkdown, style = MaterialTheme.typography.bodyLarge)

                        if (examples.isNotEmpty()) {
                            Text("Ejemplos prácticos", style = MaterialTheme.typography.titleSmall)
                            examples.forEachIndexed { i, ex ->
                                Text("${i + 1}. $ex", style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        if (exercises.isNotEmpty()) {
                            Text("Ejercicios propuestos", style = MaterialTheme.typography.titleSmall)
                            exercises.forEachIndexed { idx, ex ->
                                Text("Ejercicio ${idx + 1}: $ex", style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        if (quiz.isNotEmpty()) {
                            Text("Evaluación interactiva", style = MaterialTheme.typography.titleSmall)
                            quiz.forEachIndexed { qIdx, q ->
                                Text("${qIdx + 1}. ${q.question}", style = MaterialTheme.typography.bodyLarge)
                                q.options.forEachIndexed { optIdx, opt ->
                                    val chosen = selectedOptions[qIdx] == optIdx
                                    val isRight = q.correctIndex == optIdx
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (chosen) SlateElevated else SlateSurface
                                        ),
                                        onClick = { if (!quizSubmitted) selectedOptions[qIdx] = optIdx }
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                            Text(
                                                text = opt,
                                                color = when {
                                                    quizSubmitted && isRight -> EmeraldStatus
                                                    chosen -> WarmGold
                                                    else -> TextSecondary
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (quizSubmitted && isRight) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldStatus)
                                            }
                                        }
                                    }
                                }
                                if (quizSubmitted) {
                                    Text("Explicación: ${q.explanation}", color = WarmGold, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Button(onClick = {
                                quizSubmitted = true
                                val correct = quiz.indices.count { selectedOptions[it] == quiz[it].correctIndex }
                                val pct = (correct * 100) / quiz.size
                                viewModel.submitQuizScore(lesson, pct)
                            }) {
                                Text("Evaluar y registrar progreso")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Explorar carreras universitarias", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = careerQuery,
                    onValueChange = { careerQuery = it },
                    label = { Text("Buscar cualquier carrera") },
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { viewModel.explore(careerQuery) }) {
                    Text("Buscar")
                }
            }
        }

        items(explore.careers) { career ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                onClick = {
                    selectedCareer = career
                    viewModel.explore(career, career = career)
                }
            ) {
                Text(career, modifier = Modifier.fillMaxWidth().padding(14.dp))
            }
        }

        items(explore.subjects) { subject ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                onClick = {
                    selectedSubject = subject
                    viewModel.explore(subject, career = selectedCareer, subject = subject)
                }
            ) {
                Text("Asignatura: $subject", modifier = Modifier.fillMaxWidth().padding(14.dp), color = WarmGold)
            }
        }

        items(explore.topics) { topic ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                onClick = {
                    viewModel.createAndGenerateLesson(
                        selectedCareer.ifBlank { careerQuery.ifBlank { "Carrera General" } },
                        selectedSubject.ifBlank { "Asignatura General" },
                        topic
                    )
                }
            ) {
                Text("Generar lección: $topic", modifier = Modifier.fillMaxWidth().padding(14.dp))
            }
        }

        item {
            OutlinedTextField(
                value = customTopic,
                onValueChange = { customTopic = it },
                label = { Text("O escribe un tema personalizado") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Button(
                enabled = customTopic.isNotBlank() && !isLoading,
                onClick = {
                    viewModel.createAndGenerateLesson(
                        selectedCareer.ifBlank { "Estudio Personalizado" },
                        selectedSubject.ifBlank { "Curso a Medida" },
                        customTopic
                    )
                    customTopic = ""
                }
            ) {
                Text("Crear curso y generar lección")
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Eliminar curso") },
            text = { Text("¿Eliminar \"${target.title}\" y sus lecciones?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteCourse(target.id)
                    deleteCandidate = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancelar") }
            }
        )
    }
}
