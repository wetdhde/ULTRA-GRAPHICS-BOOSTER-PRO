package com.ultragraphics.boosterpro.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ultragraphics.boosterpro.data.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ugb_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val OVERLAY_SHOW_FPS = booleanPreferencesKey("overlay_show_fps")
        val OVERLAY_SHOW_RAM = booleanPreferencesKey("overlay_show_ram")
        val OVERLAY_SHOW_TEMP = booleanPreferencesKey("overlay_show_temp")
        val OVERLAY_SHOW_TIMER = booleanPreferencesKey("overlay_show_timer")
        val OVERLAY_OPACITY = floatPreferencesKey("overlay_opacity")
        val THERMAL_WARNING_ENABLED = booleanPreferencesKey("thermal_warning_enabled")
        val THERMAL_WARNING_THRESHOLD = floatPreferencesKey("thermal_warning_threshold")
        val AUTO_START_TIMER = booleanPreferencesKey("auto_start_timer")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            overlayEnabled = prefs[Keys.OVERLAY_ENABLED] ?: false,
            overlayShowFps = prefs[Keys.OVERLAY_SHOW_FPS] ?: true,
            overlayShowRam = prefs[Keys.OVERLAY_SHOW_RAM] ?: true,
            overlayShowTemp = prefs[Keys.OVERLAY_SHOW_TEMP] ?: true,
            overlayShowTimer = prefs[Keys.OVERLAY_SHOW_TIMER] ?: true,
            overlayOpacity = (prefs[Keys.OVERLAY_OPACITY] ?: 0.88f).coerceIn(0.35f, 1.0f),
            thermalWarningEnabled = prefs[Keys.THERMAL_WARNING_ENABLED] ?: true,
            thermalWarningThresholdC = (prefs[Keys.THERMAL_WARNING_THRESHOLD] ?: 42.0f).coerceIn(35.0f, 52.0f),
            autoStartSessionTimer = prefs[Keys.AUTO_START_TIMER] ?: true
        )
    }

    suspend fun setLanguage(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = if (code == "ar") "ar" else "en" }
    }

    suspend fun setOverlayEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OVERLAY_ENABLED] = enabled }
    }

    suspend fun setOverlayShowFps(show: Boolean) {
        context.dataStore.edit { it[Keys.OVERLAY_SHOW_FPS] = show }
    }

    suspend fun setOverlayShowRam(show: Boolean) {
        context.dataStore.edit { it[Keys.OVERLAY_SHOW_RAM] = show }
    }

    suspend fun setOverlayShowTemp(show: Boolean) {
        context.dataStore.edit { it[Keys.OVERLAY_SHOW_TEMP] = show }
    }

    suspend fun setOverlayShowTimer(show: Boolean) {
        context.dataStore.edit { it[Keys.OVERLAY_SHOW_TIMER] = show }
    }

    suspend fun setOverlayOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.OVERLAY_OPACITY] = opacity.coerceIn(0.35f, 1.0f) }
    }

    suspend fun setThermalWarningEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.THERMAL_WARNING_ENABLED] = enabled }
    }

    suspend fun setThermalWarningThreshold(tempC: Float) {
        context.dataStore.edit { it[Keys.THERMAL_WARNING_THRESHOLD] = tempC.coerceIn(35.0f, 52.0f) }
    }

    suspend fun setAutoStartTimer(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_START_TIMER] = enabled }
    }
}
