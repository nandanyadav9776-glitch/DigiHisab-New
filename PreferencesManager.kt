package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore by preferencesDataStore(name = "digihisab_prefs")

data class AppSecurityPrefs(
    val isPinEnabled: Boolean = false,
    val pinHash: String = "",
    val lastCloudSyncMs: Long = 0L,
    val preferredLanguageCode: String = "hi"
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val LAST_CLOUD_SYNC_MS = longPreferencesKey("last_cloud_sync_ms")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
    }

    val prefsFlow: Flow<AppSecurityPrefs> = context.dataStore.data.map { prefs ->
        AppSecurityPrefs(
            isPinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            lastCloudSyncMs = prefs[Keys.LAST_CLOUD_SYNC_MS] ?: 0L,
            preferredLanguageCode = prefs[Keys.LANGUAGE_CODE] ?: "hi"
        )
    }

    suspend fun setPin(pin: String) {
        val hash = sha256(pin)
        context.dataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.PIN_ENABLED] = true
        }
    }

    suspend fun disablePin() {
        context.dataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = false
        }
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        return storedHash.isNotEmpty() && sha256(pin) == storedHash
    }

    suspend fun updateLastSyncTime(timestampMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_CLOUD_SYNC_MS] = timestampMs
        }
    }

    suspend fun setLanguageCode(code: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = code
        }
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(("digihisab_salt_$input").toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
