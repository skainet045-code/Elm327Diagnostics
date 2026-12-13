package com.example.elmdiag.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Encrypted storage for private workshop settings, report details and activation state.
 * Existing garage preferences are migrated once; the plaintext store is cleared only
 * after the encrypted copy has been committed successfully.
 */
@Suppress("DEPRECATION")
class SecurePreferences(context: Context) {
    val preferences: SharedPreferences

    init {
        val appContext = context.applicationContext
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        preferences = EncryptedSharedPreferences.create(
            appContext,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        migrateLegacyPreferences(appContext, preferences)
    }

    private fun migrateLegacyPreferences(context: Context, encrypted: SharedPreferences) {
        val legacy = context.getSharedPreferences(LEGACY_FILE_NAME, Context.MODE_PRIVATE)
        val oldValues = legacy.all
        if (oldValues.isEmpty()) return
        val editor = encrypted.edit()
        oldValues.forEach { (key, value) ->
            if (encrypted.contains(key)) return@forEach
            when (value) {
                is String -> editor.putString(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
        check(editor.commit()) { "Не удалось перенести настройки в зашифрованное хранилище" }
        check(legacy.edit().clear().commit()) { "Не удалось очистить старое хранилище настроек" }
    }

    companion object {
        private const val FILE_NAME = "torqmax_secure_preferences"
        private const val LEGACY_FILE_NAME = "garage_preferences"
    }
}
