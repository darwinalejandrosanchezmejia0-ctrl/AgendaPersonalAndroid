package com.agendapersonal.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agendapersonal.app.audio.TtsPlaybackStatus
import com.agendapersonal.app.audio.TtsState
import com.agendapersonal.app.ui.theme.SlateElevated
import com.agendapersonal.app.ui.theme.TextSecondary
import com.agendapersonal.app.ui.theme.WarmGold

@Composable
fun TtsMiniPlayerBar(
    state: TtsState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.status == TtsPlaybackStatus.IDLE) return

    Card(
        colors = CardDefaults.cardColors(containerColor = SlateElevated),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = WarmGold)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.activeTitle.ifBlank { "Lectura en voz alta" },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (state.status == TtsPlaybackStatus.PAUSED) "En pausa" else "Leyendo"} · Fragmento ${state.currentChunk}/${state.totalChunks}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            if (state.status == TtsPlaybackStatus.PLAYING) {
                IconButton(onClick = onPause) {
                    Icon(Icons.Rounded.Pause, contentDescription = "Pausar", tint = WarmGold)
                }
            } else {
                IconButton(onClick = onResume) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Reanudar", tint = WarmGold)
                }
            }
            IconButton(onClick = onStop) {
                Icon(Icons.Rounded.Stop, contentDescription = "Detener", tint = TextSecondary)
            }
        }
    }
}
