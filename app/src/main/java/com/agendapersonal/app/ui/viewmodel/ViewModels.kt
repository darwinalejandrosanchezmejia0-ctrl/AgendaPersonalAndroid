package com.agendapersonal.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.agendapersonal.app.ai.BookContentPayload
import com.agendapersonal.app.ai.CourseExploreResult
import com.agendapersonal.app.ai.DevotionalStudyPayload
import com.agendapersonal.app.ai.GeneratedLessonPayload
import com.agendapersonal.app.ai.LessonQuizQuestion
import com.agendapersonal.app.ai.LibrarySearchEntry
import com.agendapersonal.app.data.model.AgendaCategory
import com.agendapersonal.app.data.model.AgendaItemEntity
import com.agendapersonal.app.data.model.AgendaType
import com.agendapersonal.app.data.model.AiProviderType
import com.agendapersonal.app.data.model.BookGenre
import com.agendapersonal.app.data.model.ChatMessage
import com.agendapersonal.app.data.model.CourseEntity
import com.agendapersonal.app.data.model.CourseLessonEntity
import com.agendapersonal.app.data.model.DevotionalEntity
import com.agendapersonal.app.data.model.NoteEntity
import com.agendapersonal.app.data.model.SavedBookEntity
import com.agendapersonal.app.data.model.UserPreferences
import com.agendapersonal.app.di.AppContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.agendapersonal.app.ai.IsoDateParser
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    val preferences = container.preferences.preferencesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences()
    )
    val agendaItems = container.agendaRepository.allItems.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val notes = container.noteRepository.allNotes.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val courses = container.courseRepository.allCourses.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
}

class AgendaViewModel(private val container: AppContainer) : ViewModel() {
    val items = container.agendaRepository.allItems.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    fun saveItem(
        id: Long = 0,
        type: AgendaType,
        title: String,
        description: String,
        scheduledAtMillis: Long,
        category: AgendaCategory,
        alarmEnabled: Boolean,
        existingSnoozeCount: Int = 0
    ) {
        viewModelScope.launch {
            val cleanTitle = container.security.sanitizeInput(title, 180)
            if (cleanTitle.isBlank()) return@launch
            container.agendaRepository.saveItem(
                AgendaItemEntity(
                    id = id,
                    type = type,
                    title = cleanTitle,
                    description = container.security.sanitizeInput(description, 1000),
                    scheduledAtMillis = scheduledAtMillis,
                    category = category,
                    alarmEnabled = alarmEnabled,
                    snoozeCount = existingSnoozeCount,
                    nextAlarmAtMillis = if (alarmEnabled) scheduledAtMillis else null
                )
            )
        }
    }

    fun toggleCompleted(item: AgendaItemEntity) {
        viewModelScope.launch { container.agendaRepository.toggleCompleted(item) }
    }

    fun deleteItem(itemId: Long) {
        viewModelScope.launch { container.agendaRepository.deleteItem(itemId) }
    }
}

class NotesViewModel(private val container: AppContainer) : ViewModel() {
    val notes = container.noteRepository.allNotes.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val speechState = container.sttManager.state

    fun saveNote(id: Long = 0, title: String, content: String, onSavedId: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val savedId = container.noteRepository.saveNote(
                NoteEntity(
                    id = id,
                    title = container.security.sanitizeInput(title, 200),
                    content = container.security.sanitizeInput(content, 20000)
                )
            )
            onSavedId(savedId)
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { container.noteRepository.deleteNote(id) }
    }

    fun startDictation(onResult: (String) -> Unit) = container.sttManager.startListening(onResult)
    fun stopDictation() = container.sttManager.stopListening()
    fun speakNote(note: NoteEntity) =
        container.ttsManager.speak(note.title, "${note.title}. ${note.content}")
}

class AssistantViewModel(private val container: AppContainer) : ViewModel() {
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val speechState = container.sttManager.state

    fun sendMessage(rawText: String, speakReply: Boolean = false) {
        val text = container.security.sanitizeInput(rawText, 2000)
        if (text.isBlank() || _isLoading.value) return

        val userMsg = ChatMessage(id = UUID.randomUUID().toString(), role = "user", text = text)
        _messages.value = _messages.value + userMsg
        _isLoading.value = true

        viewModelScope.launch {
            try {
                val agenda = container.agendaRepository.allItems.first()
                val notes = container.noteRepository.allNotes.first()
                val courses = container.courseRepository.allCourses.first()
                val result = container.aiProvider.askAssistant(text, agenda, notes, courses)

                var actionNote: String? = null
                result.command?.let { cmd ->
                    when (cmd.action) {
                        "CREATE_ACTIVITY", "CREATE_EVENT" -> {
                            val millis = IsoDateParser.parseToEpochMillis(
                                cmd.scheduledAtIso,
                                System.currentTimeMillis() + 3600_000L
                            )
                            val type =
                                if (cmd.action == "CREATE_EVENT") AgendaType.EVENTO else AgendaType.ACTIVIDAD
                            val cat = runCatching { AgendaCategory.valueOf(cmd.category) }
                                .getOrDefault(AgendaCategory.PERSONAL)
                            container.agendaRepository.saveItem(
                                AgendaItemEntity(
                                    type = type,
                                    title = cmd.title.ifBlank { "Compromiso" },
                                    description = cmd.description,
                                    scheduledAtMillis = millis,
                                    category = cat,
                                    alarmEnabled = true
                                )
                            )
                            actionNote =
                                "${if (type == AgendaType.EVENTO) "Evento" else "Actividad"} guardada con alarma"
                        }
                        "CREATE_NOTE" -> {
                            container.noteRepository.saveNote(
                                NoteEntity(
                                    title = cmd.title.ifBlank { "Apunte del Asistente" },
                                    content = cmd.content.ifBlank { cmd.description }
                                )
                            )
                            actionNote = "Apunte guardado automáticamente"
                        }
                    }
                }

                val assistantMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = "assistant",
                    text = result.reply,
                    actionApplied = actionNote
                )
                _messages.value = _messages.value + assistantMsg
                if (speakReply) {
                    container.ttsManager.speak("Asistente IA", result.reply)
                }
            } catch (e: Exception) {
                _messages.value = _messages.value + ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = "assistant",
                    text = "No fue posible conectar con el proveedor de IA: ${e.message ?: "error desconocido"}"
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun startVoiceInput() =
        container.sttManager.startListening { spoken -> sendMessage(spoken, speakReply = true) }

    fun stopVoiceInput() = container.sttManager.stopListening()
    fun speakMessage(text: String) = container.ttsManager.speak("Asistente IA", text)
    fun clearChat() {
        _messages.value = emptyList()
    }
}

class CoursesViewModel(private val container: AppContainer) : ViewModel() {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    val courses = container.courseRepository.allCourses.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _exploreResult = MutableStateFlow(CourseExploreResult())
    val exploreResult: StateFlow<CourseExploreResult> = _exploreResult.asStateFlow()

    private val _activeCourse = MutableStateFlow<CourseEntity?>(null)
    val activeCourse: StateFlow<CourseEntity?> = _activeCourse.asStateFlow()

    private val _activeLessons = MutableStateFlow<List<CourseLessonEntity>>(emptyList())
    val activeLessons: StateFlow<List<CourseLessonEntity>> = _activeLessons.asStateFlow()

    private val _activeLessonIndex = MutableStateFlow(0)
    val activeLessonIndex: StateFlow<Int> = _activeLessonIndex.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var lessonObserverJob: Job? = null

    fun explore(query: String, career: String? = null, subject: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                _exploreResult.value = container.aiProvider.exploreUniversity(query, career, subject)
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun openSavedCourse(course: CourseEntity) {
        _activeCourse.value = course
        _activeLessonIndex.value = course.lastLessonIndex.coerceAtLeast(0)
        lessonObserverJob?.cancel()
        lessonObserverJob = viewModelScope.launch {
            container.courseRepository.observeLessons(course.id).collect { list ->
                _activeLessons.value = list
                if (list.isNotEmpty() && _activeLessonIndex.value >= list.size) {
                    _activeLessonIndex.value = list.lastIndex
                }
            }
        }
    }

    fun selectLessonIndex(index: Int) {
        _activeLessonIndex.value = index
        val course = _activeCourse.value ?: return
        viewModelScope.launch {
            val updated = course.copy(
                lastLessonIndex = index,
                updatedAtMillis = System.currentTimeMillis()
            )
            _activeCourse.value = updated
            container.courseRepository.saveCourse(updated)
        }
    }

    fun createAndGenerateLesson(career: String, subject: String, topic: String) {
        val cleanTopic = container.security.sanitizeInput(topic, 250)
        if (cleanTopic.isBlank()) return
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val payload = container.aiProvider.generateLesson(career, subject, cleanTopic)
                val existing = courses.value.firstOrNull {
                    it.careerName.equals(career, true) && it.subjectName.equals(subject, true)
                }
                val now = System.currentTimeMillis()
                val courseId: Long
                val lessonIndex: Int
                val targetCourse: CourseEntity

                if (existing != null) {
                    courseId = existing.id
                    lessonIndex = existing.totalLessons
                    targetCourse = existing.copy(
                        totalLessons = existing.totalLessons + 1,
                        lastLessonIndex = lessonIndex,
                        updatedAtMillis = now
                    )
                    container.courseRepository.saveCourse(targetCourse)
                } else {
                    targetCourse = CourseEntity(
                        careerName = career,
                        subjectName = subject,
                        title = "$subject · $career",
                        lastLessonIndex = 0,
                        totalLessons = 1,
                        completedLessons = 0,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                    courseId = container.courseRepository.saveCourse(targetCourse)
                    lessonIndex = 0
                }

                container.courseRepository.saveLesson(
                    CourseLessonEntity(
                        courseId = courseId,
                        lessonIndex = lessonIndex,
                        topicTitle = payload.topicTitle,
                        theoryMarkdown = payload.theoryMarkdown,
                        practicalExamplesJson = json.encodeToString(payload.practicalExamples),
                        exercisesJson = json.encodeToString(payload.exercises),
                        quizJson = json.encodeToString(payload.quiz)
                    )
                )
                openSavedCourse(targetCourse.copy(id = courseId, lastLessonIndex = lessonIndex))
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun submitQuizScore(lesson: CourseLessonEntity, scorePercent: Int) {
        viewModelScope.launch {
            val wasCompleted = lesson.isCompleted
            container.courseRepository.saveLesson(
                lesson.copy(
                    isCompleted = true,
                    lastScore = scorePercent,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            _activeCourse.value?.let { course ->
                val updated = course.copy(
                    completedLessons = if (wasCompleted) course.completedLessons else course.completedLessons + 1,
                    lastLessonIndex = lesson.lessonIndex,
                    updatedAtMillis = System.currentTimeMillis()
                )
                _activeCourse.value = updated
                container.courseRepository.saveCourse(updated)
            }
        }
    }

    fun closeActiveCourse() {
        lessonObserverJob?.cancel()
        _activeCourse.value = null
        _activeLessons.value = emptyList()
    }

    fun deleteCourse(courseId: Long) {
        viewModelScope.launch {
            container.courseRepository.deleteCourse(courseId)
            if (_activeCourse.value?.id == courseId) {
                closeActiveCourse()
            }
        }
    }

    fun decodeExamples(lesson: CourseLessonEntity): List<String> =
        runCatching { json.decodeFromString<List<String>>(lesson.practicalExamplesJson) }.getOrDefault(emptyList())

    fun decodeExercises(lesson: CourseLessonEntity): List<String> =
        runCatching { json.decodeFromString<List<String>>(lesson.exercisesJson) }.getOrDefault(emptyList())

    fun decodeQuiz(lesson: CourseLessonEntity): List<LessonQuizQuestion> =
        runCatching { json.decodeFromString<List<LessonQuizQuestion>>(lesson.quizJson) }.getOrDefault(emptyList())

    fun speakLesson(lesson: CourseLessonEntity) {
        val examples = decodeExamples(lesson)
        val exercises = decodeExercises(lesson)
        val text = buildString {
            appendLine(lesson.topicTitle)
            appendLine(lesson.theoryMarkdown)
            examples.forEachIndexed { idx, ex -> appendLine("Ejemplo ${idx + 1}: $ex") }
            exercises.forEachIndexed { idx, ex -> appendLine("Ejercicio ${idx + 1}: $ex") }
        }
        container.ttsManager.speak(lesson.topicTitle, text)
    }
}

class LibraryViewModel(private val container: AppContainer) : ViewModel() {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    val savedBooks = container.libraryRepository.savedBooks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _results = MutableStateFlow<List<LibrarySearchEntry>>(emptyList())
    val results: StateFlow<List<LibrarySearchEntry>> = _results.asStateFlow()

    private val _selectedContent = MutableStateFlow<BookContentPayload?>(null)
    val selectedContent: StateFlow<BookContentPayload?> = _selectedContent.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun search(query: String, genre: BookGenre?) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                _results.value = container.aiProvider.searchLibrary(query, genre)
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun openBook(entry: LibrarySearchEntry, genre: BookGenre, mode: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val payload = container.aiProvider.fetchBookContent(entry.title, entry.author, genre, mode)
                _selectedContent.value = payload
                container.libraryRepository.saveBook(
                    SavedBookEntity(
                        title = payload.title,
                        author = payload.author,
                        genre = genre,
                        isPublicDomain = payload.isPublicDomain,
                        mode = payload.mode,
                        contentJson = json.encodeToString(payload)
                    )
                )
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun openSavedBook(entity: SavedBookEntity) {
        runCatching { json.decodeFromString<BookContentPayload>(entity.contentJson) }
            .onSuccess { _selectedContent.value = it }
            .onFailure { _error.value = "No se pudo abrir el libro guardado." }
    }

    fun closeBook() {
        _selectedContent.value = null
    }

    fun deleteSavedBook(id: Long) {
        viewModelScope.launch { container.libraryRepository.deleteBook(id) }
    }

    fun speakBook(payload: BookContentPayload) {
        val text = payload.fullText?.takeIf { it.isNotBlank() } ?: listOfNotNull(
            payload.presentation,
            payload.historicalContext,
            payload.chapterSummaries.joinToString("\n"),
            payload.mainPlot,
            payload.criticalAnalysis,
            payload.lessonsAndConclusions
        ).joinToString("\n\n")
        container.ttsManager.speak(payload.title, text)
    }
}

class DevotionalViewModel(private val container: AppContainer) : ViewModel() {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    val saved = container.devotionalRepository.savedDevotionals.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _currentStudy = MutableStateFlow<DevotionalStudyPayload?>(null)
    val currentStudy: StateFlow<DevotionalStudyPayload?> = _currentStudy.asStateFlow()

    private val _currentPassages = MutableStateFlow("")
    val currentPassages: StateFlow<String> = _currentPassages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun generateStudy(passages: String) {
        val clean = container.security.sanitizeInput(passages, 500)
        if (clean.isBlank()) return
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val payload = container.aiProvider.generateDevotional(clean)
                _currentStudy.value = payload
                _currentPassages.value = clean
                container.devotionalRepository.saveDevotional(
                    DevotionalEntity(
                        passages = clean,
                        centralTheme = payload.centralTheme,
                        contentJson = json.encodeToString(payload)
                    )
                )
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun openSaved(entity: DevotionalEntity) {
        runCatching { json.decodeFromString<DevotionalStudyPayload>(entity.contentJson) }
            .onSuccess {
                _currentStudy.value = it
                _currentPassages.value = entity.passages
            }
            .onFailure { _error.value = "No se pudo leer el estudio guardado." }
    }

    fun closeStudy() {
        _currentStudy.value = null
        _currentPassages.value = ""
    }

    fun deleteSaved(id: Long) {
        viewModelScope.launch { container.devotionalRepository.deleteDevotional(id) }
    }

    fun speakStudy(study: DevotionalStudyPayload) {
        val text = buildString {
            appendLine(study.centralTheme)
            appendLine(study.historicalContext)
            appendLine(study.literaryContext)
            study.passageExplanations.forEach { appendLine("${it.reference}: ${it.explanation}") }
            appendLine(study.interpretation)
            appendLine(study.crossReferencesRelation)
            study.spiritualTeachings.forEach { appendLine(it) }
            appendLine(study.practicalApplication)
            appendLine(study.conclusion)
            appendLine(study.closingPrayer)
        }
        container.ttsManager.speak(study.centralTheme, text)
    }
}

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val preferences = container.preferences.preferencesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences()
    )

    fun updateUserName(name: String) =
        viewModelScope.launch { container.preferences.updateUserName(name) }

    fun updateAiProvider(provider: AiProviderType) =
        viewModelScope.launch { container.preferences.updateAiProvider(provider) }

    fun updateTtsRate(rate: Float) {
        viewModelScope.launch {
            container.preferences.updateTtsRate(rate)
            container.ttsManager.setSpeechRate(rate)
        }
    }

    fun updateBackendUrl(url: String): Boolean {
        if (!container.security.isValidBackendUrl(url)) return false
        viewModelScope.launch { container.preferences.updateBackendUrl(url) }
        return true
    }

    suspend fun exportBackup(): String {
        val out = container.backupRepository.exportJson()
        container.preferences.recordBackupTimestamp(System.currentTimeMillis())
        return out
    }

    suspend fun restoreBackup(raw: String): Result<Unit> {
        return runCatching { container.backupRepository.restoreJson(raw) }
    }
}

class AgendaViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(container) as T
            modelClass.isAssignableFrom(AgendaViewModel::class.java) -> AgendaViewModel(container) as T
            modelClass.isAssignableFrom(NotesViewModel::class.java) -> NotesViewModel(container) as T
            modelClass.isAssignableFrom(AssistantViewModel::class.java) -> AssistantViewModel(container) as T
            modelClass.isAssignableFrom(CoursesViewModel::class.java) -> CoursesViewModel(container) as T
            modelClass.isAssignableFrom(LibraryViewModel::class.java) -> LibraryViewModel(container) as T
            modelClass.isAssignableFrom(DevotionalViewModel::class.java) -> DevotionalViewModel(container) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(container) as T
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
