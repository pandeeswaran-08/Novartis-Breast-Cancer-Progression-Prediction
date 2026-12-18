package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "breastcare_prefs")

class SessionPreferences(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val ACTIVE_USER_ID = longPreferencesKey("active_user_id")
        val INITIALIZED = booleanPreferencesKey("initialized_seed")
        val BACKEND_URL = stringPreferencesKey("backend_url")
    }

    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: false
    }

    val activeUserIdFlow: Flow<Long?> = context.dataStore.data.map { prefs ->
        val id = prefs[Keys.ACTIVE_USER_ID] ?: -1L
        if (id > 0L) id else null
    }

    val isInitializedFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.INITIALIZED] ?: false
    }

    val backendUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.BACKEND_URL]?.takeIf { it.isNotBlank() } ?: BuildConfig.DEFAULT_BACKEND_URL
    }

    suspend fun setBackendUrl(url: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BACKEND_URL] = url.trim()
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setActiveUserId(userId: Long?) {
        context.dataStore.edit { prefs ->
            if (userId != null && userId > 0L) {
                prefs[Keys.ACTIVE_USER_ID] = userId
            } else {
                prefs.remove(Keys.ACTIVE_USER_ID)
            }
        }
    }

    suspend fun markInitialized() {
        context.dataStore.edit { prefs ->
            prefs[Keys.INITIALIZED] = true
        }
    }
}
