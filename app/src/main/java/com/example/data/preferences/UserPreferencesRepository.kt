package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "agentflow_prefs")

data class RunnerSettings(
    val userId: String = "demo_user_001",
    val timeoutSeconds: Int = 30,
    val prettyJson: Boolean = true,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val TIMEOUT_SECONDS = intPreferencesKey("timeout_seconds")
        val PRETTY_JSON = booleanPreferencesKey("pretty_json")
    }

    val runnerSettings: Flow<RunnerSettings> = context.dataStore.data.map { prefs ->
        RunnerSettings(
            userId = prefs[Keys.USER_ID]?.takeIf { it.isNotBlank() } ?: "demo_user_001",
            timeoutSeconds = prefs[Keys.TIMEOUT_SECONDS]?.coerceIn(5, 180) ?: 30,
            prettyJson = prefs[Keys.PRETTY_JSON] ?: true,
        )
    }

    suspend fun updateSettings(userId: String, timeoutSeconds: Int, prettyJson: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_ID] = userId.trim().ifBlank { "demo_user_001" }
            prefs[Keys.TIMEOUT_SECONDS] = timeoutSeconds.coerceIn(5, 180)
            prefs[Keys.PRETTY_JSON] = prettyJson
        }
    }

    suspend fun setPrettyJson(prettyJson: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PRETTY_JSON] = prettyJson
        }
    }
}
