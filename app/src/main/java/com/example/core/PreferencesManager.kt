package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fittrack_prefs")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

class PreferencesManager(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val STEP_BASELINE_DATE = stringPreferencesKey("step_baseline_date")
        val STEP_BASELINE_RAW = intPreferencesKey("step_baseline_raw")
        val JOINED_CHALLENGES = stringSetPreferencesKey("joined_challenge_ids")
        val HEALTH_CONNECT_PREFERRED = booleanPreferencesKey("health_connect_sync_preferred")
    }

    val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    val stepBaselineFlow: Flow<Pair<String, Int>> = context.dataStore.data.map { prefs ->
        val date = prefs[Keys.STEP_BASELINE_DATE] ?: ""
        val raw = prefs[Keys.STEP_BASELINE_RAW] ?: -1
        date to raw
    }

    suspend fun saveStepBaseline(dateKey: String, rawSensorCount: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STEP_BASELINE_DATE] = dateKey
            prefs[Keys.STEP_BASELINE_RAW] = rawSensorCount
        }
    }

    val joinedChallengesFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.JOINED_CHALLENGES] ?: setOf("weekly_50k_steps", "weekly_4_workouts")
    }

    suspend fun toggleChallengeJoined(challengeId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.JOINED_CHALLENGES] ?: setOf("weekly_50k_steps", "weekly_4_workouts")
            prefs[Keys.JOINED_CHALLENGES] = if (challengeId in current) {
                current - challengeId
            } else {
                current + challengeId
            }
        }
    }

    val healthConnectPreferredFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.HEALTH_CONNECT_PREFERRED] ?: true
    }

    suspend fun setHealthConnectPreferred(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HEALTH_CONNECT_PREFERRED] = enabled
        }
    }
}
