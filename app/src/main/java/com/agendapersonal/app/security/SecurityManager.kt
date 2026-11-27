package com.agendapersonal.app.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecurityManager(context: Context) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val encryptedPrefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "agenda_secure_store",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveClientSessionToken(token: String) {
        encryptedPrefs.edit().putString("client_session_token", token).apply()
    }

    fun getClientSessionToken(): String? =
        encryptedPrefs.getString("client_session_token", null)

    fun sanitizeInput(raw: String, maxLength: Int = 4000): String =
        InputValidator.sanitizeInput(raw, maxLength)

    fun isValidBackendUrl(url: String): Boolean =
        InputValidator.isValidBackendUrl(url)
}
