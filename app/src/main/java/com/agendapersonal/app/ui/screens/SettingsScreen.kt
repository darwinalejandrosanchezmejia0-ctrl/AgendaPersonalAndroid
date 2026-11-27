package com.agendapersonal.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.agendapersonal.app.alarm.AlarmScheduler
import com.agendapersonal.app.data.model.AiProviderType
import com.agendapersonal.app.ui.theme.TextSecondary
import com.agendapersonal.app.ui.theme.WarmGold
import com.agendapersonal.app.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    alarmScheduler: AlarmScheduler,
    onOpenExactAlarmSettings: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var nameInput by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    var backendInput by remember(prefs.backendBaseUrl) { mutableStateOf(prefs.backendBaseUrl) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val json = viewModel.exportBackup()
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                }
            }
            statusMessage = "Copia de seguridad guardada correctamente."
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }
            viewModel.restoreBackup(raw)
                .onSuccess { statusMessage = "Datos restaurados desde el respaldo." }
                .onFailure { statusMessage = "El archivo no es un respaldo válido." }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it },
            label = { Text("Nombre para el saludo") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            viewModel.updateUserName(nameInput)
            statusMessage = "Nombre actualizado."
        }) {
            Text("Guardar nombre")
        }

        Text("Proveedor de Inteligencia Artificial", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiProviderType.entries.forEach { provider ->
                FilterChip(
                    selected = prefs.aiProvider == provider,
                    onClick = { viewModel.updateAiProvider(provider) },
                    label = { Text(provider.displayName) }
                )
            }
        }

        OutlinedTextField(
            value = backendInput,
            onValueChange = { backendInput = it },
            label = { Text("URL del servidor seguro de IA") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            statusMessage = if (viewModel.updateBackendUrl(backendInput)) {
                "Servidor de IA actualizado."
            } else {
                "La URL ingresada no es válida."
            }
        }) {
            Text("Actualizar servidor IA")
        }

        Text("Velocidad de lectura en voz alta: ${"%.1f".format(prefs.ttsSpeechRate)}x")
        Slider(
            value = prefs.ttsSpeechRate,
            onValueChange = { viewModel.updateTtsRate(it) },
            valueRange = 0.6f..1.8f
        )

        OutlinedButton(onClick = onOpenExactAlarmSettings, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (alarmScheduler.canScheduleExactAlarms()) "Permiso de alarmas exactas activo"
                else "Autorizar alarmas exactas en Android"
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { exportLauncher.launch("agenda-personal-respaldo.json") },
                modifier = Modifier.weight(1f)
            ) {
                Text("Exportar JSON")
            }
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("application/json")) },
                modifier = Modifier.weight(1f)
            ) {
                Text("Restaurar JSON")
            }
        }

        prefs.lastBackupAtMillis?.let { ts ->
            val fmt = SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("es", "ES"))
            Text(
                "Último respaldo exportado: ${fmt.format(Date(ts))}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        statusMessage?.let {
            Text(it, color = WarmGold, style = MaterialTheme.typography.bodyMedium)
        }

        Text(
            "Las credenciales privadas de inteligencia artificial residen únicamente en el servidor backend; nunca dentro del APK.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}
