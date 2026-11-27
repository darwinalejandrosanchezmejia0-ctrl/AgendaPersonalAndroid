package com.agendapersonal.app.data.repository

import com.agendapersonal.app.alarm.AlarmScheduler
import com.agendapersonal.app.data.local.AgendaDao
import com.agendapersonal.app.data.local.BookDao
import com.agendapersonal.app.data.local.CourseDao
import com.agendapersonal.app.data.local.DevotionalDao
import com.agendapersonal.app.data.local.NoteDao
import com.agendapersonal.app.data.model.AgendaItemEntity
import com.agendapersonal.app.data.model.CourseEntity
import com.agendapersonal.app.data.model.CourseLessonEntity
import com.agendapersonal.app.data.model.DevotionalEntity
import com.agendapersonal.app.data.model.FullBackupPayload
import com.agendapersonal.app.data.model.NoteEntity
import com.agendapersonal.app.data.model.SavedBookEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AgendaRepository(
    private val dao: AgendaDao,
    private val alarmScheduler: AlarmScheduler
) {
    val allItems: Flow<List<AgendaItemEntity>> = dao.observeAll()

    suspend fun saveItem(item: AgendaItemEntity): Long {
        val now = System.currentTimeMillis()
        val toSave = item.copy(
            title = item.title.trim(),
            description = item.description.trim(),
            nextAlarmAtMillis = if (item.alarmEnabled && !item.isCompleted) {
                item.nextAlarmAtMillis ?: item.scheduledAtMillis
            } else null,
            updatedAtMillis = now
        )
        val id = dao.upsert(toSave)
        val persisted = toSave.copy(id = if (item.id == 0L) id else item.id)
        if (persisted.alarmEnabled && !persisted.isCompleted) {
            alarmScheduler.scheduleAlarm(persisted)
        } else {
            alarmScheduler.cancelAlarm(persisted.id)
        }
        return persisted.id
    }

    suspend fun toggleCompleted(item: AgendaItemEntity) {
        val updated = item.copy(
            isCompleted = !item.isCompleted,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.update(updated)
        if (updated.isCompleted) {
            alarmScheduler.cancelAlarm(updated.id)
        } else if (updated.alarmEnabled) {
            alarmScheduler.scheduleAlarm(updated)
        }
    }

    suspend fun deleteItem(itemId: Long) {
        alarmScheduler.cancelAlarm(itemId)
        dao.deleteById(itemId)
    }
}

class NoteRepository(private val dao: NoteDao) {
    val allNotes: Flow<List<NoteEntity>> = dao.observeAll()
    fun searchNotes(query: String): Flow<List<NoteEntity>> = dao.search(query)

    suspend fun saveNote(note: NoteEntity): Long {
        val now = System.currentTimeMillis()
        return dao.upsert(
            note.copy(
                title = note.title.trim().ifEmpty { "Apunte sin título" },
                updatedAtMillis = now
            )
        )
    }

    suspend fun deleteNote(noteId: Long) = dao.deleteById(noteId)
}

class CourseRepository(private val dao: CourseDao) {
    val allCourses: Flow<List<CourseEntity>> = dao.observeAllCourses()
    fun observeLessons(courseId: Long): Flow<List<CourseLessonEntity>> =
        dao.observeLessonsForCourse(courseId)

    suspend fun saveCourse(course: CourseEntity): Long = dao.upsertCourse(course)
    suspend fun saveLesson(lesson: CourseLessonEntity): Long = dao.upsertLesson(lesson)
    suspend fun deleteCourse(courseId: Long) {
        dao.deleteLessonsForCourse(courseId)
        dao.deleteCourse(courseId)
    }
}

class LibraryRepository(private val dao: BookDao) {
    val savedBooks: Flow<List<SavedBookEntity>> = dao.observeAll()
    suspend fun saveBook(book: SavedBookEntity): Long = dao.upsert(book)
    suspend fun deleteBook(id: Long) = dao.deleteById(id)
}

class DevotionalRepository(private val dao: DevotionalDao) {
    val savedDevotionals: Flow<List<DevotionalEntity>> = dao.observeAll()
    suspend fun saveDevotional(item: DevotionalEntity): Long = dao.upsert(item)
    suspend fun deleteDevotional(id: Long) = dao.deleteById(id)
}

class BackupRepository(
    private val agendaDao: AgendaDao,
    private val noteDao: NoteDao,
    private val courseDao: CourseDao,
    private val bookDao: BookDao,
    private val devotionalDao: DevotionalDao,
    private val alarmScheduler: AlarmScheduler
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    suspend fun exportJson(): String {
        val payload = FullBackupPayload(
            exportedAtMillis = System.currentTimeMillis(),
            agendaItems = agendaDao.getAllOnce(),
            notes = noteDao.getAllOnce(),
            courses = courseDao.getAllCoursesOnce(),
            lessons = courseDao.getAllLessonsOnce(),
            books = bookDao.getAllOnce(),
            devotionals = devotionalDao.getAllOnce()
        )
        return json.encodeToString(payload)
    }

    suspend fun restoreJson(rawJson: String) {
        val payload = json.decodeFromString<FullBackupPayload>(rawJson)
        payload.agendaItems.forEach { item ->
            agendaDao.upsert(item)
            if (item.alarmEnabled && !item.isCompleted) alarmScheduler.scheduleAlarm(item)
        }
        payload.notes.forEach { noteDao.upsert(it) }
        payload.courses.forEach { courseDao.upsertCourse(it) }
        payload.lessons.forEach { courseDao.upsertLesson(it) }
        payload.books.forEach { bookDao.upsert(it) }
        payload.devotionals.forEach { devotionalDao.upsert(it) }
    }
}
