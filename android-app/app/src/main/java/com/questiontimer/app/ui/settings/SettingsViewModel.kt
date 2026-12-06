package com.questiontimer.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.questiontimer.app.QuestionTimerApp
import com.questiontimer.app.model.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as QuestionTimerApp

    val themeMode: StateFlow<ThemeMode> = app.preferencesManager.themeMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeMode.SYSTEM
        )

    val floatingEnabled: StateFlow<Boolean> = app.preferencesManager.floatingEnabled
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            app.preferencesManager.setThemeMode(mode)
        }
    }

    fun setFloatingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            app.preferencesManager.setFloatingEnabled(enabled)
        }
    }

    fun resetFloatingPosition() {
        viewModelScope.launch {
            app.preferencesManager.resetOverlayPosition()
        }
    }

    fun recordAccessibilityConsent() {
        viewModelScope.launch {
            app.preferencesManager.setAccessibilityConsentGiven(true)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            app.sessionRepository.clearAllSessions()
        }
    }
}
