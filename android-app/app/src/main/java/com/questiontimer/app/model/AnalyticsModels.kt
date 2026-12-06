package com.questiontimer.app.model

data class DashboardStats(
    val totalQuestions: Int = 0,
    val totalTimeMs: Long = 0L,
    val averageTimeMs: Long = 0L,
    val fastestTimeMs: Long? = null,
    val slowestTimeMs: Long? = null,
    val todayQuestions: Int = 0,
    val todayAverageTimeMs: Long = 0L,
    val todayTotalTimeMs: Long = 0L
)

enum class StatsPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

data class ChartBucket(
    val label: String,
    val questionCount: Int,
    val averageTimeMs: Long,
    val totalTimeMs: Long
)

data class TrendPoint(
    val sessionNumber: Int,
    val durationMs: Long,
    val label: String
)

data class StatisticsUiState(
    val selectedPeriod: StatsPeriod = StatsPeriod.DAILY,
    val totalQuestions: Int = 0,
    val totalTimeMs: Long = 0L,
    val averageTimeMs: Long = 0L,
    val fastestTimeMs: Long? = null,
    val slowestTimeMs: Long? = null,
    val periodBuckets: List<ChartBucket> = emptyList(),
    val recentTrend: List<TrendPoint> = emptyList()
)
