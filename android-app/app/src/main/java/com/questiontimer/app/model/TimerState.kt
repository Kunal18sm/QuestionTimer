package com.questiontimer.app.model

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

sealed class TimerStatus {
    data object Idle : TimerStatus()
    data class Running(
        val startEpochMs: Long,
        val startElapsedMs: Long,
        val elapsedMs: Long
    ) : TimerStatus()
}

data class CompletedSessionSummary(
    val sessionNumber: Int,
    val durationMs: Long,
    val endEpochMs: Long
)
