package com.agendapersonal.app

import com.agendapersonal.app.data.model.AgendaCategory
import com.agendapersonal.app.data.model.AgendaItemEntity
import com.agendapersonal.app.data.model.AgendaType
import com.agendapersonal.app.data.model.FullBackupPayload
import com.agendapersonal.app.data.model.NoteEntity
import com.agendapersonal.app.security.InputValidator
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupAndValidationTest {

    @Test
    fun sanitizeInputRemovesNullBytesAndTrimsToLimit() {
        val cleaned = InputValidator.sanitizeInput("  Hola\u0000 Mundo  ", maxLength = 7)
        assertEquals("Hola Mu", cleaned)
    }

    @Test
    fun validatesBackendUrlsStrictly() {
        assertTrue(InputValidator.isValidBackendUrl("https://ejemplo.run.app"))
        assertTrue(InputValidator.isValidBackendUrl("http://10.0.2.2:3000"))
        assertFalse(InputValidator.isValidBackendUrl("javascript:alert(1)"))
        assertFalse(InputValidator.isValidBackendUrl("not-a-url"))
    }

    @Test
    fun backupPayloadRoundTripsCleanly() {
        val json = Json { ignoreUnknownKeys = true }
        val payload = FullBackupPayload(
            exportedAtMillis = 123456L,
            agendaItems = listOf(
                AgendaItemEntity(
                    id = 1L,
                    type = AgendaType.EVENTO,
                    title = "Conferencia",
                    scheduledAtMillis = 999999L,
                    category = AgendaCategory.ESTUDIO
                )
            ),
            notes = listOf(NoteEntity(id = 2L, title = "Apunte", content = "Contenido")),
            courses = emptyList(),
            lessons = emptyList(),
            books = emptyList(),
            devotionals = emptyList()
        )
        val encoded = json.encodeToString(payload)
        val decoded = json.decodeFromString<FullBackupPayload>(encoded)
        assertEquals("Conferencia", decoded.agendaItems.first().title)
        assertEquals("Apunte", decoded.notes.first().title)
    }
}
