package com.agendapersonal.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.agendapersonal.app.data.model.AgendaItemEntity
import com.agendapersonal.app.data.model.CourseEntity
import com.agendapersonal.app.data.model.CourseLessonEntity
import com.agendapersonal.app.data.model.DevotionalEntity
import com.agendapersonal.app.data.model.NoteEntity
import com.agendapersonal.app.data.model.SavedBookEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AgendaDao {
    @Query("SELECT * FROM agenda_items ORDER BY scheduledAtMillis ASC")
    fun observeAll(): Flow<List<AgendaItemEntity>>

    @Query("SELECT * FROM agenda_items")
    suspend fun getAllOnce(): List<AgendaItemEntity>

    @Query("SELECT * FROM agenda_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AgendaItemEntity?

    @Query("SELECT * FROM agenda_items WHERE alarmEnabled = 1 AND nextAlarmAtMillis IS NOT NULL")
    suspend fun getAllActiveAlarms(): List<AgendaItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AgendaItemEntity): Long

    @Update
    suspend fun update(item: AgendaItemEntity)

    @Query("DELETE FROM agenda_items WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getAllOnce(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' ORDER BY updatedAtMillis DESC")
    fun search(query: String): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity): Long

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CourseDao {
    @Query("SELECT * FROM courses ORDER BY updatedAtMillis DESC")
    fun observeAllCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses")
    suspend fun getAllCoursesOnce(): List<CourseEntity>

    @Query("SELECT * FROM course_lessons WHERE courseId = :courseId ORDER BY lessonIndex ASC")
    fun observeLessonsForCourse(courseId: Long): Flow<List<CourseLessonEntity>>

    @Query("SELECT * FROM course_lessons")
    suspend fun getAllLessonsOnce(): List<CourseLessonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCourse(course: CourseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLesson(lesson: CourseLessonEntity): Long

    @Query("DELETE FROM courses WHERE id = :courseId")
    suspend fun deleteCourse(courseId: Long)

    @Query("DELETE FROM course_lessons WHERE courseId = :courseId")
    suspend fun deleteLessonsForCourse(courseId: Long)
}

@Dao
interface BookDao {
    @Query("SELECT * FROM saved_books ORDER BY savedAtMillis DESC")
    fun observeAll(): Flow<List<SavedBookEntity>>

    @Query("SELECT * FROM saved_books")
    suspend fun getAllOnce(): List<SavedBookEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(book: SavedBookEntity): Long

    @Query("DELETE FROM saved_books WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DevotionalDao {
    @Query("SELECT * FROM devotionals ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<DevotionalEntity>>

    @Query("SELECT * FROM devotionals")
    suspend fun getAllOnce(): List<DevotionalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(devotional: DevotionalEntity): Long

    @Query("DELETE FROM devotionals WHERE id = :id")
    suspend fun deleteById(id: Long)
}
