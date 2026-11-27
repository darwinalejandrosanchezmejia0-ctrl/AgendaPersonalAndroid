package com.agendapersonal.app.security

import java.net.URI

object InputValidator {
    fun sanitizeInput(raw: String, maxLength: Int = 4000): String {
        return raw.replace("\u0000", "").trim().take(maxLength)
    }

    fun isValidBackendUrl(url: String): Boolean {
        return try {
            val uri = URI(url.trim())
            (uri.scheme == "https" || uri.scheme == "http") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }
}
