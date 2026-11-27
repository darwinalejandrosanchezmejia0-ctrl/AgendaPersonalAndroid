package com.agendapersonal.app

import com.agendapersonal.app.ai.AssistantReply
import com.agendapersonal.app.ai.IsoDateParser
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class AssistantDateParsingAndCourseTest {

    @Test
    fun parsesUtcOffsetAndLocalIsoTimestamps() {
        val fallback = 1_700_000_000_000L

        val utc = IsoDateParser.parseToEpochMillis("2026-11-28T15:00:00Z", fallback)
        assertEquals(Instant.parse("2026-11-28T15:00:00Z").toEpochMilli(), utc)

        val offset = IsoDateParser.parseToEpochMillis("2026-11-28T09:00:00-06:00", fallback)
        assertEquals(Instant.parse("2026-11-28T15:00:00Z").toEpochMilli(), offset)

        val invalid = IsoDateParser.parseToEpochMillis("no-es-fecha", fallback)
        assertEquals(fallback, invalid)
    }

    @Test
    fun serializesAndDecodesAssistantReplyCleanly() {
        val json = Json { ignoreUnknownKeys = true }
        val raw = """
            {
              "reply": "Actividad agendada para mañana a las 9:00.",
              "command": {
                "action": "CREATE_ACTIVITY",
                "title": "Estudiar Derecho",
                "description": "Repaso general",
                "scheduledAtIso": "2026-11-28T09:00:00-06:00",
                "category": "ESTUDIO",
                "content": ""
              }
            }
        """.trimIndent()
        val parsed = json.decodeFromString<AssistantReply>(raw)
        assertEquals("CREATE_ACTIVITY", parsed.command?.action)
        assertEquals("Estudiar Derecho", parsed.command?.title)
        val reEncoded = json.encodeToString(parsed)
        assertTrue(reEncoded.contains("CREATE_ACTIVITY"))
    }
}
