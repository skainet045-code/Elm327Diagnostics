package com.example.elmdiag.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.core.content.edit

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

    /** Stores workshop/master identity fields only in the encrypted preference file. */
    fun saveMasterProfile(name: String, workshop: String, phone: String, email: String) {
        preferences.edit {
            putString("master_profile_name", name)
            putString("master_profile_workshop", workshop)
            putString("master_profile_phone", phone)
            putString("master_profile_email", email)
        }
    }

    /** Stores report issuer/requisites without exposing them in plaintext XML preferences. */
    fun saveReportRequisites(company: String, taxId: String, address: String, contact: String) {
        preferences.edit {
            putString("report_requisites_company", company)
            putString("report_requisites_tax_id", taxId)
            putString("report_requisites_address", address)
            putString("report_requisites_contact", contact)
        }
    }

    /** Stores activation state and optional activation reference in encrypted storage. */
    fun saveActivationStatus(status: String, activationReference: String? = null) {
        preferences.edit {
            putString("activation_status", status)
            if (activationReference == null) remove("activation_reference")
            else putString("activation_reference", activationReference)
        }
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
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toMutableSet())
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
