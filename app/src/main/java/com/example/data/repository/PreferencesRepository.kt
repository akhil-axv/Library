package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.folioDataStore: DataStore<Preferences> by preferencesDataStore(name = "folio_prefs")

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class ReaderSurfaceMode(val label: String) {
    MATCH_APP("Auto"),
    LIGHT("Light"),
    DARK("Dark"),
    SEPIA("Sepia")
}

enum class ReaderFontFamily(val label: String) {
    SERIF("Newsreader"),
    SANS("Inter"),
    MONO("JetBrains")
}

data class ReaderPreferences(
    val appThemeMode: AppThemeMode = AppThemeMode.LIGHT,
    val readerSurfaceMode: ReaderSurfaceMode = ReaderSurfaceMode.MATCH_APP,
    val fontFamily: ReaderFontFamily = ReaderFontFamily.SERIF,
    val fontSizeSp: Float = 18f,
    val lineHeightMultiplier: Float = 1.6f,
    val offlineModeEnabled: Boolean = true
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val READER_SURFACE_MODE = stringPreferencesKey("reader_surface_mode")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_HEIGHT = floatPreferencesKey("line_height")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode_enabled")
    }

    val preferencesFlow: Flow<ReaderPreferences> = context.folioDataStore.data.map { prefs ->
        ReaderPreferences(
            appThemeMode = prefs[Keys.APP_THEME_MODE]?.let {
                runCatching { AppThemeMode.valueOf(it) }.getOrNull()
            } ?: AppThemeMode.LIGHT,
            readerSurfaceMode = prefs[Keys.READER_SURFACE_MODE]?.let {
                runCatching { ReaderSurfaceMode.valueOf(it) }.getOrNull()
            } ?: ReaderSurfaceMode.MATCH_APP,
            fontFamily = prefs[Keys.FONT_FAMILY]?.let {
                runCatching { ReaderFontFamily.valueOf(it) }.getOrNull()
            } ?: ReaderFontFamily.SERIF,
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 18f).coerceIn(14f, 26f),
            lineHeightMultiplier = (prefs[Keys.LINE_HEIGHT] ?: 1.6f).coerceIn(1.25f, 2.0f),
            offlineModeEnabled = prefs[Keys.OFFLINE_MODE] ?: true
        )
    }

    suspend fun setAppThemeMode(mode: AppThemeMode) {
        context.folioDataStore.edit { it[Keys.APP_THEME_MODE] = mode.name }
    }

    suspend fun setReaderSurfaceMode(mode: ReaderSurfaceMode) {
        context.folioDataStore.edit { it[Keys.READER_SURFACE_MODE] = mode.name }
    }

    suspend fun setFontFamily(family: ReaderFontFamily) {
        context.folioDataStore.edit { it[Keys.FONT_FAMILY] = family.name }
    }

    suspend fun setFontSize(sizeSp: Float) {
        context.folioDataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(14f, 26f) }
    }

    suspend fun setLineHeight(multiplier: Float) {
        context.folioDataStore.edit { it[Keys.LINE_HEIGHT] = multiplier.coerceIn(1.25f, 2.0f) }
    }

    suspend fun setOfflineMode(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.OFFLINE_MODE] = enabled }
    }
}
