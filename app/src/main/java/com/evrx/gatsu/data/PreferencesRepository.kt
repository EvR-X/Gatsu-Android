package com.evrx.gatsu.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("gatsu_preferences")

data class ReadingPreferences(
    val theme: String = "system",
    val orientation: String = "vertical",
    val direction: String = "ltr",
    val spacing: String = "normal",
    val continuous: Boolean = false,
    val resume: Boolean = true,
    val rememberFolder: Boolean = true,
    val automaticUpdates: Boolean = true,
    val lastFolder: String? = null
)

class PreferencesRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme")
    private val orientationKey = stringPreferencesKey("orientation")
    private val directionKey = stringPreferencesKey("direction")
    private val spacingKey = stringPreferencesKey("spacing")
    private val continuousKey = booleanPreferencesKey("continuous")
    private val resumeKey = booleanPreferencesKey("resume")
    private val rememberFolderKey = booleanPreferencesKey("remember_folder")
    private val automaticUpdatesKey = booleanPreferencesKey("automatic_updates")
    private val lastFolderKey = stringPreferencesKey("last_folder_uri")

    val preferences: Flow<ReadingPreferences> = context.dataStore.data.map { prefs ->
        ReadingPreferences(
            theme = prefs[themeKey] ?: "system",
            orientation = prefs[orientationKey] ?: "vertical",
            direction = prefs[directionKey] ?: "ltr",
            spacing = prefs[spacingKey] ?: "normal",
            continuous = prefs[continuousKey] ?: false,
            resume = prefs[resumeKey] ?: true,
            rememberFolder = prefs[rememberFolderKey] ?: true,
            automaticUpdates = prefs[automaticUpdatesKey] ?: true,
            lastFolder = prefs[lastFolderKey]
        )
    }

    suspend fun setTheme(value: String) = context.dataStore.edit { it[themeKey] = value }
    suspend fun setOrientation(value: String) = context.dataStore.edit { it[orientationKey] = value }
    suspend fun setDirection(value: String) = context.dataStore.edit { it[directionKey] = value }
    suspend fun setSpacing(value: String) = context.dataStore.edit { it[spacingKey] = value }
    suspend fun setContinuous(value: Boolean) = context.dataStore.edit { it[continuousKey] = value }
    suspend fun setResume(value: Boolean) = context.dataStore.edit { it[resumeKey] = value }
    suspend fun setRememberFolder(value: Boolean) = context.dataStore.edit { it[rememberFolderKey] = value }
    suspend fun setAutomaticUpdates(value: Boolean) = context.dataStore.edit { it[automaticUpdatesKey] = value }
    suspend fun setLastFolder(value: String?) = context.dataStore.edit {
        if (value == null) it.remove(lastFolderKey) else it[lastFolderKey] = value
    }
}
