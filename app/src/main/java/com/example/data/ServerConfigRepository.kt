package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.serverPrefsDataStore by preferencesDataStore(name = "oner_erp_server_prefs")

data class SavedLoginPreferences(
    val company: String = "Oner Systems Limited",
    val location: String = "Head Office",
    val username: String = "OnerUser",
)

object ServerHistoryCodec {
    private const val MAX_SAVED_IPS = 25

    fun decode(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()
    }

    fun prepend(existing: List<String>, newUrl: String): List<String> {
        val cleaned = newUrl.trim()
        if (cleaned.isEmpty()) return existing
        return (listOf(cleaned) + existing.filterNot { it.equals(cleaned, ignoreCase = true) })
            .take(MAX_SAVED_IPS)
    }

    fun encode(items: List<String>): String = items.joinToString("\n")
}

class ServerConfigRepository(private val context: Context) {

    private val savedServerUrlKey = stringPreferencesKey("saved_server_url")
    private val savedServerHistoryKey = stringPreferencesKey("saved_server_history")
    private val savedCompanyKey = stringPreferencesKey("saved_company")
    private val savedLocationKey = stringPreferencesKey("saved_location")
    private val savedUsernameKey = stringPreferencesKey("saved_username")

    val savedServerUrl: Flow<String> = context.serverPrefsDataStore.data.map { prefs ->
        prefs[savedServerUrlKey] ?: DEFAULT_SERVER_URL
    }

    val savedIpHistory: Flow<List<String>> = context.serverPrefsDataStore.data.map { prefs ->
        ServerHistoryCodec.decode(prefs[savedServerHistoryKey])
    }

    val savedLoginPrefs: Flow<SavedLoginPreferences> = context.serverPrefsDataStore.data.map { prefs ->
        SavedLoginPreferences(
            company = prefs[savedCompanyKey] ?: "Oner Systems Limited",
            location = prefs[savedLocationKey] ?: "Head Office",
            username = prefs[savedUsernameKey] ?: "OnerUser",
        )
    }

    suspend fun saveServerUrl(url: String) {
        val cleaned = url.trim()
        if (cleaned.isEmpty()) return
        context.serverPrefsDataStore.edit { prefs ->
            prefs[savedServerUrlKey] = cleaned
            val currentHistory = ServerHistoryCodec.decode(prefs[savedServerHistoryKey])
            val updatedHistory = ServerHistoryCodec.prepend(currentHistory, cleaned)
            prefs[savedServerHistoryKey] = ServerHistoryCodec.encode(updatedHistory)
        }
    }

    suspend fun removeSavedIp(url: String) {
        context.serverPrefsDataStore.edit { prefs ->
            val currentHistory = ServerHistoryCodec.decode(prefs[savedServerHistoryKey])
            val remaining = currentHistory.filterNot { it.equals(url.trim(), ignoreCase = true) }
            prefs[savedServerHistoryKey] = ServerHistoryCodec.encode(remaining)
            if (prefs[savedServerUrlKey]?.equals(url.trim(), ignoreCase = true) == true) {
                prefs[savedServerUrlKey] = remaining.firstOrNull() ?: DEFAULT_SERVER_URL
            }
        }
    }

    suspend fun saveLoginSession(company: String, location: String, username: String) {
        context.serverPrefsDataStore.edit { prefs ->
            prefs[savedCompanyKey] = company
            prefs[savedLocationKey] = location
            prefs[savedUsernameKey] = username
        }
    }
}
