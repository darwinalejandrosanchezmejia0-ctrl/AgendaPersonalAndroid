package com.agendapersonal.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.agendapersonal.app.data.model.AgendaCategory
import com.agendapersonal.app.data.model.AgendaItemEntity
import com.agendapersonal.app.data.model.AgendaType
import com.agendapersonal.app.data.model.BookGenre
import com.agendapersonal.app.data.model.CourseEntity
import com.agendapersonal.app.data.model.CourseLessonEntity
import com.agendapersonal.app.data.model.DevotionalEntity
import com.agendapersonal.app.data.model.NoteEntity
import com.agendapersonal.app.data.model.SavedBookEntity

class AgendaTypeConverters {
    @TypeConverter
    fun fromAgendaType(value: AgendaType): String = value.name

    @TypeConverter
    fun toAgendaType(value: String): AgendaType =
        runCatching { AgendaType.valueOf(value) }.getOrDefault(AgendaType.ACTIVIDAD)

    @TypeConverter
    fun fromAgendaCategory(value: AgendaCategory): String = value.name

    @TypeConverter
    fun toAgendaCategory(value: String): AgendaCategory =
        runCatching { AgendaCategory.valueOf(value) }.getOrDefault(AgendaCategory.PERSONAL)

    @TypeConverter
    fun fromBookGenre(value: BookGenre): String = value.name

    @TypeConverter
    fun toBookGenre(value: String): BookGenre =
        runCatching { BookGenre.valueOf(value) }.getOrDefault(BookGenre.OTROS_GENEROS)
}

@Database(
    entities = [
        AgendaItemEntity::class,
        NoteEntity::class,
        CourseEntity::class,
        CourseLessonEntity::class,
        SavedBookEntity::class,
        DevotionalEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(AgendaTypeConverters::class)
abstract class AgendaDatabase : RoomDatabase() {
    abstract fun agendaDao(): AgendaDao
    abstract fun noteDao(): NoteDao
    abstract fun courseDao(): CourseDao
    abstract fun bookDao(): BookDao
    abstract fun devotionalDao(): DevotionalDao

    companion object {
        @Volatile
        private var INSTANCE: AgendaDatabase? = null

        fun getInstance(context: Context): AgendaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AgendaDatabase::class.java,
                    "agenda_personal.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
