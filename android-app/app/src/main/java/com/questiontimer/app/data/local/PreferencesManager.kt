package com.questiontimer.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.questiontimer.app.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "question_timer_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FLOATING_ENABLED = booleanPreferencesKey("floating_enabled")
        val OVERLAY_X = intPreferencesKey("overlay_x")
        val OVERLAY_Y = intPreferencesKey("overlay_y")
        val OVERLAY_POSITION_RESET_TOKEN = intPreferencesKey("overlay_reset_token")
        val ACCESSIBILITY_CONSENT = booleanPreferencesKey("accessibility_consent")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
    }

    val floatingEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.FLOATING_ENABLED] ?: false
    }

    val overlayPosition: Flow<Pair<Int, Int>> = context.dataStore.data.map { prefs ->
        val x = prefs[Keys.OVERLAY_X] ?: DEFAULT_OVERLAY_X
        val y = prefs[Keys.OVERLAY_Y] ?: DEFAULT_OVERLAY_Y
        x to y
    }

    val overlayResetToken: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[Keys.OVERLAY_POSITION_RESET_TOKEN] ?: 0
    }

    val accessibilityConsentGiven: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACCESSIBILITY_CONSENT] ?: false
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setFloatingEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FLOATING_ENABLED] = enabled
        }
    }

    suspend fun saveOverlayPosition(x: Int, y: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OVERLAY_X] = x
            prefs[Keys.OVERLAY_Y] = y
        }
    }

    suspend fun resetOverlayPosition() {
        context.dataStore.edit { prefs ->
            prefs[Keys.OVERLAY_X] = DEFAULT_OVERLAY_X
            prefs[Keys.OVERLAY_Y] = DEFAULT_OVERLAY_Y
            prefs[Keys.OVERLAY_POSITION_RESET_TOKEN] =
                (prefs[Keys.OVERLAY_POSITION_RESET_TOKEN] ?: 0) + 1
        }
    }

    suspend fun setAccessibilityConsentGiven(given: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCESSIBILITY_CONSENT] = given
        }
    }

    companion object {
        const val DEFAULT_OVERLAY_X = 32
        const val DEFAULT_OVERLAY_Y = 280
    }
}
