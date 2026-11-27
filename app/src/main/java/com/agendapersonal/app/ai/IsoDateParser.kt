package com.agendapersonal.app.ai

import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId

object IsoDateParser {
    fun parseToEpochMillis(iso: String, fallbackMillis: Long): Long {
        val clean = iso.trim()
        if (clean.isBlank()) return fallbackMillis
        return runCatching { OffsetDateTime.parse(clean).toInstant().toEpochMilli() }
            .recoverCatching { Instant.parse(clean).toEpochMilli() }
            .recoverCatching {
                LocalDateTime.parse(clean).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
            .getOrElse { fallbackMillis }
    }
}
