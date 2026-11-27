package com.agendapersonal.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

enum class AgendaType {
    ACTIVIDAD,
    EVENTO
}

enum class AgendaCategory(val displayName: String) {
    PERSONAL("Personal"),
    TRABAJO("Trabajo"),
    ESTUDIO("Estudio"),
    SALUD("Salud"),
    ESPIRITUAL("Espiritual"),
    OTRO("Otro")
}

enum class BookGenre(val displayName: String) {
    NOVELA("Novela"),
    CIENCIA_FICCION("Ciencia ficción"),
    FILOSOFIA("Filosofía"),
    PSICOLOGIA("Psicología"),
    HISTORIA("Historia"),
    TEATRO("Teatro"),
    TEOLOGIA("Teología"),
    BIOGRAFIA("Biografía"),
    POESIA("Poesía"),
    LITERATURA_CLASICA("Literatura clásica"),
    DESARROLLO_PERSONAL("Desarrollo personal"),
    MISTERIO("Misterio"),
    OTROS_GENEROS("Otros géneros")
}

enum class AiProviderType(val displayName: String, val backendId: String) {
    GEMINI_FREE("Gemini API (Modalidad Gratuita · Backend Seguro)", "gemini-free")
}

@Serializable
@Entity(tableName = "agenda_items")
data class AgendaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: AgendaType,
    val title: String,
    val description: String = "",
    val scheduledAtMillis: Long,
    val category: AgendaCategory = AgendaCategory.PERSONAL,
    val isCompleted: Boolean = false,
    val alarmEnabled: Boolean = true,
    val snoozeCount: Int = 0,
    val nextAlarmAtMillis: Long? = scheduledAtMillis,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val careerName: String,
    val subjectName: String,
    val title: String,
    val lastLessonIndex: Int = 0,
    val totalLessons: Int = 0,
    val completedLessons: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "course_lessons")
data class CourseLessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val lessonIndex: Int,
    val topicTitle: String,
    val theoryMarkdown: String,
    val practicalExamplesJson: String,
    val exercisesJson: String,
    val quizJson: String,
    val isCompleted: Boolean = false,
    val lastScore: Int? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "saved_books")
data class SavedBookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val genre: BookGenre,
    val isPublicDomain: Boolean,
    val mode: String, // "FULL_BOOK" | "DETAILED_SUMMARY"
    val contentJson: String,
    val savedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "devotionals")
data class DevotionalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val passages: String,
    val centralTheme: String,
    val contentJson: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Serializable
data class UserPreferences(
    val userName: String = "Usuario",
    val aiProvider: AiProviderType = AiProviderType.GEMINI_FREE,
    val ttsSpeechRate: Float = 1.0f,
    val backendBaseUrl: String = "",
    val lastBackupAtMillis: Long? = null
)

@Serializable
data class ChatMessage(
    val id: String,
    val role: String, // "user" | "assistant"
    val text: String,
    val actionApplied: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Serializable
data class FullBackupPayload(
    val exportedAtMillis: Long,
    val agendaItems: List<AgendaItemEntity>,
    val notes: List<NoteEntity>,
    val courses: List<CourseEntity>,
    val lessons: List<CourseLessonEntity>,
    val books: List<SavedBookEntity>,
    val devotionals: List<DevotionalEntity>
)
