package com.questiontimer.app.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.questiontimer.app.QuestionTimerApp
import com.questiontimer.app.model.CompletedSessionSummary
import com.questiontimer.app.model.DashboardStats
import com.questiontimer.app.model.TimerStatus
import com.questiontimer.app.util.AnalyticsCalculator
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as QuestionTimerApp

    val stats: StateFlow<DashboardStats> = app.sessionRepository
        .observeAllSessionsDesc()
        .map { sessions -> AnalyticsCalculator.computeDashboardStats(sessions) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardStats()
        )

    val timerStatus: StateFlow<TimerStatus> = app.timerEngine.timerStatus

    val lastCompletedSession: SharedFlow<CompletedSessionSummary> = app.timerEngine.lastCompletedSession

    val floatingEnabled: StateFlow<Boolean> = app.preferencesManager.floatingEnabled
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    fun toggleQuickTimer() {
        when (timerStatus.value) {
            is TimerStatus.Idle -> app.timerEngine.startTimer()
            is TimerStatus.Running -> app.timerEngine.stopTimerFromButton()
        }
    }

    fun setFloatingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            app.preferencesManager.setFloatingEnabled(enabled)
        }
    }
}
