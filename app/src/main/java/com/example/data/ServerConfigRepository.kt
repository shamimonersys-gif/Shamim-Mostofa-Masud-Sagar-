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

class ServerConfigRepository(private val context: Context) {

    private val savedServerUrlKey = stringPreferencesKey("saved_server_url")
    private val savedCompanyKey = stringPreferencesKey("saved_company")
    private val savedLocationKey = stringPreferencesKey("saved_location")
    private val savedUsernameKey = stringPreferencesKey("saved_username")

    val savedServerUrl: Flow<String> = context.serverPrefsDataStore.data.map { prefs ->
        prefs[savedServerUrlKey] ?: DEFAULT_SERVER_URL
    }

    val savedLoginPrefs: Flow<SavedLoginPreferences> = context.serverPrefsDataStore.data.map { prefs ->
        SavedLoginPreferences(
            company = prefs[savedCompanyKey] ?: "Oner Systems Limited",
            location = prefs[savedLocationKey] ?: "Head Office",
            username = prefs[savedUsernameKey] ?: "OnerUser",
        )
    }

    suspend fun saveServerUrl(url: String) {
        context.serverPrefsDataStore.edit { prefs ->
            prefs[savedServerUrlKey] = url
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
