package com.questiontimer.app.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.questiontimer.app.QuestionTimerApp
import com.questiontimer.app.model.StatisticsUiState
import com.questiontimer.app.model.StatsPeriod
import com.questiontimer.app.util.AnalyticsCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class StatisticsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as QuestionTimerApp).sessionRepository

    private val selectedPeriod = MutableStateFlow(StatsPeriod.DAILY)

    val uiState: StateFlow<StatisticsUiState> = combine(
        repository.observeAllSessionsAsc(),
        selectedPeriod
    ) { sessionsAsc, period ->
        AnalyticsCalculator.computeStatistics(sessionsAsc, period)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatisticsUiState()
    )

    fun selectPeriod(period: StatsPeriod) {
        selectedPeriod.value = period
    }
}
