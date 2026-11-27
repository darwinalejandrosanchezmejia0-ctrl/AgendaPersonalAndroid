package com.agendapersonal.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.agendapersonal.app.BuildConfig
import com.agendapersonal.app.data.model.AiProviderType
import com.agendapersonal.app.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "agenda_prefs")

class PreferencesDataStore(private val context: Context) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val BACKEND_URL = stringPreferencesKey("backend_url")
        val LAST_BACKUP = longPreferencesKey("last_backup")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val provider = runCatching {
            AiProviderType.valueOf(prefs[Keys.AI_PROVIDER] ?: AiProviderType.GEMINI_FREE.name)
        }.getOrDefault(AiProviderType.GEMINI_FREE)

        UserPreferences(
            userName = prefs[Keys.USER_NAME] ?: "Usuario",
            aiProvider = provider,
            ttsSpeechRate = prefs[Keys.TTS_RATE] ?: 1.0f,
            backendBaseUrl = prefs[Keys.BACKEND_URL] ?: BuildConfig.BACKEND_BASE_URL,
            lastBackupAtMillis = prefs[Keys.LAST_BACKUP]
        )
    }

    suspend fun updateUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.trim().ifEmpty { "Usuario" } }
    }

    suspend fun updateAiProvider(provider: AiProviderType) {
        context.dataStore.edit { it[Keys.AI_PROVIDER] = provider.name }
    }

    suspend fun updateTtsRate(rate: Float) {
        context.dataStore.edit { it[Keys.TTS_RATE] = rate.coerceIn(0.6f, 1.8f) }
    }

    suspend fun updateBackendUrl(url: String) {
        context.dataStore.edit { it[Keys.BACKEND_URL] = url.trim().trimEnd('/') }
    }

    suspend fun recordBackupTimestamp(millis: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP] = millis }
    }
}
