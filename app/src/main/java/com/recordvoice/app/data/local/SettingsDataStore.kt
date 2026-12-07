package com.recordvoice.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "recordvoice_settings")

/** Enum-ish values are stored as strings for forward compatibility. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Persistent app settings via DataStore (Preferences). Exposes typed
 * properties backed by a cold [Flow] so UI can observe changes.
 */
class SettingsDataStore(private val context: Context) {

    private val store = context.settingsDataStore

    val themeMode: Flow<ThemeMode> = store.data.map { p ->
        ThemeMode.valueOf(p[THEME_MODE] ?: ThemeMode.SYSTEM.name)
    }

    val persianDigits: Flow<Boolean> = store.data.map { p ->
        p[PERSIAN_DIGITS] ?: true
    }

    val sortBy: Flow<String> = store.data.map { p ->
        p[SORT_BY] ?: "newest"
    }

    val defaultCategory: Flow<String> = store.data.map { p ->
        p[DEFAULT_CATEGORY] ?: Recording.Categories.VOICE
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[THEME_MODE] = mode.name }
    }

    suspend fun setPersianDigits(enabled: Boolean) {
        store.edit { it[PERSIAN_DIGITS] = enabled }
    }

    suspend fun setSortBy(sort: String) {
        store.edit { it[SORT_BY] = sort }
    }

    suspend fun setDefaultCategory(category: String) {
        store.edit { it[DEFAULT_CATEGORY] = category }
    }

    companion object {
        private val THEME_MODE = stringPreferencesKey("theme_mode")
        private val PERSIAN_DIGITS = booleanPreferencesKey("persian_digits")
        private val SORT_BY = stringPreferencesKey("sort_by")
        private val DEFAULT_CATEGORY = stringPreferencesKey("default_category")
    }
}
