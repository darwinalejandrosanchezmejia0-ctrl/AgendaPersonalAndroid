package com.agendapersonal.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.agendapersonal.app.alarm.AlarmScheduler
import com.agendapersonal.app.data.model.AgendaCategory
import com.agendapersonal.app.data.model.AgendaItemEntity
import com.agendapersonal.app.data.model.AgendaType
import com.agendapersonal.app.ui.theme.ObsidianBg
import com.agendapersonal.app.ui.theme.SlateSurface
import com.agendapersonal.app.ui.theme.TextSecondary
import com.agendapersonal.app.ui.theme.WarmGold
import com.agendapersonal.app.ui.viewmodel.AgendaViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaScreen(
    viewModel: AgendaViewModel,
    alarmScheduler: AlarmScheduler,
    onOpenExactAlarmSettings: () -> Unit
) {
    val items by viewModel.items.collectAsState()
    var showPast by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf<AgendaCategory?>(null) }
    var editingItem by remember { mutableStateOf<AgendaItemEntity?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<AgendaItemEntity?>(null) }

    val now = System.currentTimeMillis()
    val filtered = items
        .filter { if (showPast) it.scheduledAtMillis < now else it.scheduledAtMillis >= now - 60_000L }
        .filter { selectedCategoryFilter == null || it.category == selectedCategoryFilter }

    val fmt = SimpleDateFormat("EEE dd MMM · HH:mm", Locale("es", "ES"))

    Scaffold(
        containerColor = ObsidianBg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingItem = null; showEditorDialog = true },
                containerColor = WarmGold,
                contentColor = ObsidianBg
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nueva actividad")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            if (!alarmScheduler.canScheduleExactAlarms()) {
                TextButton(onClick = onOpenExactAlarmSettings) {
                    Text("Autorizar permiso de alarmas exactas", color = WarmGold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !showPast, onClick = { showPast = false }, label = { Text("Próximas") })
                FilterChip(selected = showPast, onClick = { showPast = true }, label = { Text("Pasadas") })
            }
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedCategoryFilter == null,
                    onClick = { selectedCategoryFilter = null },
                    label = { Text("Todas") }
                )
                AgendaCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategoryFilter == cat,
                        onClick = { selectedCategoryFilter = cat },
                        label = { Text(cat.displayName) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))

            if (filtered.isEmpty()) {
                Text(
                    text = if (showPast) "No hay registros pasados en esta categoría." else "No hay actividades ni eventos próximos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 24.dp)
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SlateSurface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingItem = item; showEditorDialog = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { viewModel.toggleCompleted(item) }) {
                                    Icon(
                                        if (item.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "Completar",
                                        tint = WarmGold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    if (item.description.isNotBlank()) {
                                        Text(item.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2)
                                    }
                                    Text(
                                        "${item.type.name} · ${item.category.displayName} · ${fmt.format(Date(item.scheduledAtMillis))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    if (item.alarmEnabled && !item.isCompleted) {
                                        Text(
                                            "Alarma activa (Posposiciones: ${item.snoozeCount}/3)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmGold
                                        )
                                    }
                                }
                                IconButton(onClick = { editingItem = item; showEditorDialog = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar", tint = TextSecondary)
                                }
                                IconButton(onClick = { deleteCandidate = item }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Eliminar")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        val initialMillis = editingItem?.scheduledAtMillis ?: (System.currentTimeMillis() + 15 * 60_000L)
        var title by remember(editingItem) { mutableStateOf(editingItem?.title ?: "") }
        var description by remember(editingItem) { mutableStateOf(editingItem?.description ?: "") }
        var type by remember(editingItem) { mutableStateOf(editingItem?.type ?: AgendaType.ACTIVIDAD) }
        var category by remember(editingItem) { mutableStateOf(editingItem?.category ?: AgendaCategory.PERSONAL) }
        var alarmEnabled by remember(editingItem) { mutableStateOf(editingItem?.alarmEnabled ?: true) }
        var scheduledMillis by remember(editingItem) { mutableLongStateOf(initialMillis) }
        var showDatePicker by remember { mutableStateOf(false) }
        var showTimePicker by remember { mutableStateOf(false) }

        val cal = remember(scheduledMillis) {
            Calendar.getInstance().apply { timeInMillis = scheduledMillis }
        }
        val previewFmt = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("es", "ES"))

        AlertDialog(
            onDismissRequest = { showEditorDialog = false },
            title = { Text(if (editingItem == null) "Nuevo registro en Agenda" else "Editar registro") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = type == AgendaType.ACTIVIDAD,
                            onClick = { type = AgendaType.ACTIVIDAD },
                            label = { Text("Actividad") }
                        )
                        FilterChip(
                            selected = type == AgendaType.EVENTO,
                            onClick = { type = AgendaType.EVENTO },
                            label = { Text("Evento") }
                        )
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Título") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Descripción") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AgendaCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.displayName) }
                            )
                        }
                    }
                    Text("Programado: ${previewFmt.format(Date(scheduledMillis))}", color = WarmGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                            Text("Elegir fecha")
                        }
                        OutlinedButton(onClick = { showTimePicker = true }, modifier = Modifier.weight(1f)) {
                            Text("Elegir hora")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Activar alarma real", modifier = Modifier.weight(1f))
                        Switch(checked = alarmEnabled, onCheckedChange = { alarmEnabled = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        viewModel.saveItem(
                            id = editingItem?.id ?: 0,
                            type = type,
                            title = title,
                            description = description,
                            scheduledAtMillis = scheduledMillis,
                            category = category,
                            alarmEnabled = alarmEnabled,
                            existingSnoozeCount = if (editingItem?.scheduledAtMillis == scheduledMillis) {
                                editingItem?.snoozeCount ?: 0
                            } else {
                                0
                            }
                        )
                        showEditorDialog = false
                    }
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showEditorDialog = false }) { Text("Cancelar") }
            }
        )

        if (showDatePicker) {
            val utcState = rememberDatePickerState(
                initialSelectedDateMillis = scheduledMillis + TimeZone.getDefault().getOffset(scheduledMillis)
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        utcState.selectedDateMillis?.let { selectedUtc ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = selectedUtc
                            }
                            val updated = Calendar.getInstance().apply {
                                timeInMillis = scheduledMillis
                                set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                            }
                            scheduledMillis = updated.timeInMillis
                        }
                        showDatePicker = false
                    }) { Text("Aceptar") }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
                }
            ) {
                DatePicker(state = utcState)
            }
        }

        if (showTimePicker) {
            val timeState = rememberTimePickerState(
                initialHour = cal.get(Calendar.HOUR_OF_DAY),
                initialMinute = cal.get(Calendar.MINUTE),
                is24Hour = true
            )
            AlertDialog(
                onDismissRequest = { showTimePicker = false },
                title = { Text("Seleccionar hora") },
                text = { TimePicker(state = timeState) },
                confirmButton = {
                    TextButton(onClick = {
                        val updated = Calendar.getInstance().apply {
                            timeInMillis = scheduledMillis
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                            set(Calendar.SECOND, 0)
                        }
                        scheduledMillis = updated.timeInMillis
                        showTimePicker = false
                    }) { Text("Aceptar") }
                },
                dismissButton = {
                    TextButton(onClick = { showTimePicker = false }) { Text("Cancelar") }
                }
            )
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Confirmar eliminación") },
            text = { Text("¿Eliminar \"${target.title}\"? Su alarma asociada se cancelará inmediatamente.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteItem(target.id)
                    deleteCandidate = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancelar") }
            }
        )
    }
}
