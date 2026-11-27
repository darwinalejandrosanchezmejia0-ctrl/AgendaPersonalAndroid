package com.agendapersonal.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.agendapersonal.app.data.model.AgendaType
import com.agendapersonal.app.ui.theme.HairlineBorder
import com.agendapersonal.app.ui.theme.SlateElevated
import com.agendapersonal.app.ui.theme.SlateSurface
import com.agendapersonal.app.ui.theme.TextSecondary
import com.agendapersonal.app.ui.theme.WarmGold
import com.agendapersonal.app.ui.viewmodel.HomeViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigate: (String) -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()
    val items by viewModel.agendaItems.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val courses by viewModel.courses.collectAsState()

    val pendingActivities = items.filter { it.type == AgendaType.ACTIVIDAD && !it.isCompleted }
    val upcomingEvents = items.filter { it.type == AgendaType.EVENTO && !it.isCompleted }.take(3)
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 12 -> "Buenos días"
        hour < 19 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    val fmt = SimpleDateFormat("dd MMM · HH:mm", Locale("es", "ES"))

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SlateElevated)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Logotipo Agenda Personal",
                            tint = WarmGold,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "AGENDA PERSONAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = WarmGold
                        )
                        Text(
                            text = "$greeting, ${prefs.userName}",
                            style = MaterialTheme.typography.headlineLarge
                        )
                    }
                }
                IconButton(onClick = { onNavigate("settings") }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Ajustes", tint = WarmGold)
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = SlateSurface)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Resumen de actividades pendientes", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${pendingActivities.size} actividades pendientes · ${notes.size} apuntes · ${courses.size} cursos",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        item {
            Text("Acceso rápido", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard("Apuntes", Icons.Rounded.EditNote, Modifier.weight(1f)) { onNavigate("notes") }
                QuickCard("Asistente IA", Icons.Rounded.AutoAwesome, Modifier.weight(1f)) { onNavigate("assistant") }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard("Cursos", Icons.Rounded.School, Modifier.weight(1f)) { onNavigate("courses") }
                QuickCard("Biblioteca", Icons.Rounded.MenuBook, Modifier.weight(1f)) { onNavigate("library") }
                QuickCard("Devocional", Icons.Rounded.Book, Modifier.weight(1f)) { onNavigate("devotional") }
            }
        }

        item {
            Text("Próximos eventos", style = MaterialTheme.typography.titleMedium)
        }

        if (upcomingEvents.isEmpty()) {
            item {
                Text(
                    "No hay eventos próximos programados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        } else {
            items(upcomingEvents, key = { it.id }) { ev ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate("agenda") }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(ev.title, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${fmt.format(Date(ev.scheduledAtMillis))} · ${ev.category.displayName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCard(title: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = WarmGold)
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}
