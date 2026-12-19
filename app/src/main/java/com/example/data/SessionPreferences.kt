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
import org.json.JSONArray
import org.json.JSONObject

data class RecentPdfDocument(
    val uriString: String,
    val fileName: String,
    val fileSizeBytes: Long,
    val openedAt: Long,
)

private val Context.dataStore by preferencesDataStore(name = "breastcare_prefs")

class SessionPreferences(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val ACTIVE_USER_ID = longPreferencesKey("active_user_id")
        val INITIALIZED = booleanPreferencesKey("initialized_seed")
        val BACKEND_URL = stringPreferencesKey("backend_url")
        val RECENT_PDFS = stringPreferencesKey("recent_pdfs_json")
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

    val recentPdfsFlow: Flow<List<RecentPdfDocument>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENT_PDFS].orEmpty()
        parseRecentPdfs(raw)
    }

    suspend fun addRecentPdf(doc: RecentPdfDocument) {
        context.dataStore.edit { prefs ->
            val current = parseRecentPdfs(prefs[Keys.RECENT_PDFS].orEmpty())
                .filterNot { it.uriString == doc.uriString }
            val updated = (listOf(doc) + current).take(15)
            prefs[Keys.RECENT_PDFS] = serializeRecentPdfs(updated)
        }
    }

    suspend fun removeRecentPdf(uriString: String) {
        context.dataStore.edit { prefs ->
            val updated = parseRecentPdfs(prefs[Keys.RECENT_PDFS].orEmpty())
                .filterNot { it.uriString == uriString }
            prefs[Keys.RECENT_PDFS] = serializeRecentPdfs(updated)
        }
    }

    private fun parseRecentPdfs(raw: String): List<RecentPdfDocument> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                RecentPdfDocument(
                    uriString = obj.optString("uri"),
                    fileName = obj.optString("name"),
                    fileSizeBytes = obj.optLong("size", 0L),
                    openedAt = obj.optLong("openedAt", 0L),
                )
            }.filter { it.uriString.isNotBlank() && it.fileName.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun serializeRecentPdfs(items: List<RecentPdfDocument>): String {
        return JSONArray().apply {
            items.forEach { doc ->
                put(
                    JSONObject().apply {
                        put("uri", doc.uriString)
                        put("name", doc.fileName)
                        put("size", doc.fileSizeBytes)
                        put("openedAt", doc.openedAt)
                    },
                )
            }
        }.toString()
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
