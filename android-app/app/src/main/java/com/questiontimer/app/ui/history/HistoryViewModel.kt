package com.questiontimer.app.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.questiontimer.app.QuestionTimerApp
import com.questiontimer.app.data.local.SessionEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as QuestionTimerApp).sessionRepository

    val sessions: StateFlow<List<SessionEntity>> = repository
        .observeAllSessionsDesc()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    private val _selectionMode = MutableStateFlow(false)
    val selectionMode: StateFlow<Boolean> = _selectionMode.asStateFlow()

    fun enterSelectionMode(initialId: Long? = null) {
        _selectionMode.value = true
        if (initialId != null) {
            _selectedIds.value = setOf(initialId)
        }
    }

    fun exitSelectionMode() {
        _selectionMode.value = false
        _selectedIds.value = emptySet()
    }

    fun toggleSelection(id: Long) {
        val current = _selectedIds.value
        val updated = if (id in current) current - id else current + id
        _selectedIds.value = updated
        if (updated.isEmpty()) {
            _selectionMode.value = false
        }
    }

    fun selectAll() {
        val all = sessions.value.map { it.id }.toSet()
        if (all.isNotEmpty()) {
            _selectionMode.value = true
            _selectedIds.value = all
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            repository.deleteSession(id)
        }
    }

    fun deleteSelectedSessions() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.deleteSessions(ids)
            exitSelectionMode()
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllSessions()
            exitSelectionMode()
        }
    }
}
