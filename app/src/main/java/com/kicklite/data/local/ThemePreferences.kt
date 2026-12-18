package com.kicklite.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "theme_preferences")

@Singleton
class ThemePreferences @Inject constructor(
    private val context: Context
) {
    private val THEME_KEY = stringPreferencesKey("selected_theme")

    fun getThemePreference(): Flow<String?> {
        return context.themeDataStore.data.map { preferences ->
            preferences[THEME_KEY]
        }
    }

    suspend fun saveThemePreference(themeValue: String) {
        context.themeDataStore.edit { preferences ->
            preferences[THEME_KEY] = themeValue
        }
    }

    private val PALETTE_KEY = stringPreferencesKey("color_palette")
    private val DYNAMIC_KEY = booleanPreferencesKey("dynamic_color")
    private val AMOLED_KEY = booleanPreferencesKey("amoled_black")

    fun getPaletteId(): Flow<String?> = context.themeDataStore.data.map { it[PALETTE_KEY] }
    fun getDynamicColor(): Flow<Boolean> = context.themeDataStore.data.map { it[DYNAMIC_KEY] ?: false }
    fun getAmoled(): Flow<Boolean> = context.themeDataStore.data.map { it[AMOLED_KEY] ?: false }

    suspend fun savePaletteId(id: String) {
        context.themeDataStore.edit { it[PALETTE_KEY] = id }
    }

    suspend fun saveDynamicColor(enabled: Boolean) {
        context.themeDataStore.edit { it[DYNAMIC_KEY] = enabled }
    }

    suspend fun saveAmoled(enabled: Boolean) {
        context.themeDataStore.edit { it[AMOLED_KEY] = enabled }
    }
}
