package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.EnergyLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "studypulse_prefs")

data class StudyPreferences(
    val isDarkMode: Boolean = true,
    val energyLevel: EnergyLevel = EnergyLevel.MEDIUM,
    val terrariumPoints: Int = 2,
    val streakDays: Int = 4,
    val isSeeded: Boolean = false
)

class AppPreferencesManager(private val context: Context) {
    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val ENERGY_LEVEL = stringPreferencesKey("energy_level")
        val TERRARIUM_POINTS = intPreferencesKey("terrarium_points")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val IS_SEEDED = booleanPreferencesKey("is_seeded")
    }

    val preferencesFlow: Flow<StudyPreferences> = context.dataStore.data.map { prefs ->
        val energyName = prefs[Keys.ENERGY_LEVEL] ?: EnergyLevel.MEDIUM.name
        StudyPreferences(
            isDarkMode = prefs[Keys.IS_DARK_MODE] ?: true,
            energyLevel = EnergyLevel.entries.firstOrNull { it.name == energyName } ?: EnergyLevel.MEDIUM,
            terrariumPoints = prefs[Keys.TERRARIUM_POINTS] ?: 2,
            streakDays = prefs[Keys.STREAK_DAYS] ?: 4,
            isSeeded = prefs[Keys.IS_SEEDED] ?: false
        )
    }

    suspend fun setDarkMode(isDark: Boolean) {
        context.dataStore.edit { it[Keys.IS_DARK_MODE] = isDark }
    }

    suspend fun setEnergyLevel(level: EnergyLevel) {
        context.dataStore.edit { it[Keys.ENERGY_LEVEL] = level.name }
    }

    suspend fun incrementTerrarium() {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.TERRARIUM_POINTS] ?: 2
            prefs[Keys.TERRARIUM_POINTS] = current + 1
        }
    }

    suspend fun setStreakDays(days: Int) {
        context.dataStore.edit { it[Keys.STREAK_DAYS] = days }
    }

    suspend fun markSeeded() {
        context.dataStore.edit { it[Keys.IS_SEEDED] = true }
    }
}
