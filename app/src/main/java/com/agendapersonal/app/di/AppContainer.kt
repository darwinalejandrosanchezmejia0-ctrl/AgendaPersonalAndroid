package com.agendapersonal.app.di

import android.content.Context
import com.agendapersonal.app.BuildConfig
import com.agendapersonal.app.ai.AiProvider
import com.agendapersonal.app.ai.BackendProxyAiProvider
import com.agendapersonal.app.alarm.AlarmScheduler
import com.agendapersonal.app.audio.SpeechToTextManager
import com.agendapersonal.app.audio.TextToSpeechManager
import com.agendapersonal.app.data.local.AgendaDatabase
import com.agendapersonal.app.data.local.PreferencesDataStore
import com.agendapersonal.app.data.repository.AgendaRepository
import com.agendapersonal.app.data.repository.BackupRepository
import com.agendapersonal.app.data.repository.CourseRepository
import com.agendapersonal.app.data.repository.DevotionalRepository
import com.agendapersonal.app.data.repository.LibraryRepository
import com.agendapersonal.app.data.repository.NoteRepository
import com.agendapersonal.app.security.SecurityManager
import kotlinx.coroutines.flow.first

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AgendaDatabase by lazy { AgendaDatabase.getInstance(appContext) }
    val preferences: PreferencesDataStore by lazy { PreferencesDataStore(appContext) }
    val security: SecurityManager by lazy { SecurityManager(appContext) }
    val alarmScheduler: AlarmScheduler by lazy { AlarmScheduler(appContext) }
    val sttManager: SpeechToTextManager by lazy { SpeechToTextManager(appContext) }
    val ttsManager: TextToSpeechManager by lazy { TextToSpeechManager(appContext) }

    val agendaRepository: AgendaRepository by lazy {
        AgendaRepository(database.agendaDao(), alarmScheduler)
    }
    val noteRepository: NoteRepository by lazy { NoteRepository(database.noteDao()) }
    val courseRepository: CourseRepository by lazy { CourseRepository(database.courseDao()) }
    val libraryRepository: LibraryRepository by lazy { LibraryRepository(database.bookDao()) }
    val devotionalRepository: DevotionalRepository by lazy {
        DevotionalRepository(database.devotionalDao())
    }
    val backupRepository: BackupRepository by lazy {
        BackupRepository(
            database.agendaDao(),
            database.noteDao(),
            database.courseDao(),
            database.bookDao(),
            database.devotionalDao(),
            alarmScheduler
        )
    }

    val aiProvider: AiProvider by lazy {
        BackendProxyAiProvider(
            baseUrlProvider = {
                preferences.preferencesFlow.first().backendBaseUrl
                    .ifBlank { BuildConfig.BACKEND_BASE_URL }
            },
            providerIdProvider = {
                preferences.preferencesFlow.first().aiProvider.backendId
            }
        )
    }
}
