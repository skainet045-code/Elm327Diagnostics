package com.example.elmdiag.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.core.content.edit

/**
 * Encrypted private preferences with a one-time migration from the legacy
 * plaintext file. Values are copied using their original SharedPreferences type.
 */
object SecurePreferences {
    fun open(context: Context, name: String): SharedPreferences {
        val app = context.applicationContext
        val encrypted = EncryptedSharedPreferences.create(
            app,
            "${name}_encrypted",
            MasterKey.Builder(app)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        migrateLegacy(app, name, encrypted)
        return encrypted
    }

    // Synchronous commits are intentional: do not remove plaintext until the encrypted copy is durable.
    @Suppress("ApplySharedPref", "UseKtx")
    private fun migrateLegacy(context: Context, name: String, encrypted: SharedPreferences) {
        val legacy = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        if (legacy.all.isEmpty()) return
        val editor = encrypted.edit()
        legacy.all.forEach { (key, value) ->
            if (!encrypted.contains(key)) {
                when (value) {
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                }
            }
        }
        check(editor.commit()) { "Could not migrate encrypted preferences" }
        // Keep the plaintext source until the encrypted copy has committed.
        check(legacy.edit().clear().commit()) { "Could not remove plaintext legacy preferences" }
    }
}
