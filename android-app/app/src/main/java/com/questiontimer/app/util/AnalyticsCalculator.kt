package com.questiontimer.app.util

import com.questiontimer.app.data.local.SessionEntity
import com.questiontimer.app.model.ChartBucket
import com.questiontimer.app.model.DashboardStats
import com.questiontimer.app.model.StatisticsUiState
import com.questiontimer.app.model.StatsPeriod
import com.questiontimer.app.model.TrendPoint
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

object AnalyticsCalculator {

    fun computeDashboardStats(
        sessions: List<SessionEntity>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DashboardStats {
        if (sessions.isEmpty()) return DashboardStats()

        val todayStr = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val totalQuestions = sessions.size
        val totalTimeMs = sessions.sumOf { it.durationMs }
        val averageTimeMs = totalTimeMs / totalQuestions
        val fastestTimeMs = sessions.minOfOrNull { it.durationMs }
        val slowestTimeMs = sessions.maxOfOrNull { it.durationMs }

        val todaySessions = sessions.filter {
            it.startDate == todayStr ||
                Instant.ofEpochMilli(it.startTimestampMs).atZone(zoneId).toLocalDate() == today
        }
        val todayQuestions = todaySessions.size
        val todayTotalTimeMs = todaySessions.sumOf { it.durationMs }
        val todayAverageTimeMs = if (todayQuestions > 0) todayTotalTimeMs / todayQuestions else 0L

        return DashboardStats(
            totalQuestions = totalQuestions,
            totalTimeMs = totalTimeMs,
            averageTimeMs = averageTimeMs,
            fastestTimeMs = fastestTimeMs,
            slowestTimeMs = slowestTimeMs,
            todayQuestions = todayQuestions,
            todayAverageTimeMs = todayAverageTimeMs,
            todayTotalTimeMs = todayTotalTimeMs
        )
    }

    fun computeStatistics(
        sessionsAsc: List<SessionEntity>,
        period: StatsPeriod,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): StatisticsUiState {
        if (sessionsAsc.isEmpty()) {
            return StatisticsUiState(selectedPeriod = period)
        }

        val totalQuestions = sessionsAsc.size
        val totalTimeMs = sessionsAsc.sumOf { it.durationMs }
        val averageTimeMs = totalTimeMs / totalQuestions
        val fastestTimeMs = sessionsAsc.minOfOrNull { it.durationMs }
        val slowestTimeMs = sessionsAsc.maxOfOrNull { it.durationMs }

        val buckets = when (period) {
            StatsPeriod.DAILY -> buildDailyBuckets(sessionsAsc, today, zoneId)
            StatsPeriod.WEEKLY -> buildWeeklyBuckets(sessionsAsc, today, zoneId)
            StatsPeriod.MONTHLY -> buildMonthlyBuckets(sessionsAsc, today, zoneId)
        }

        val recentTrend = sessionsAsc.takeLast(20).map { session ->
            TrendPoint(
                sessionNumber = session.sessionNumber,
                durationMs = session.durationMs,
                label = "#${session.sessionNumber}"
            )
        }

        return StatisticsUiState(
            selectedPeriod = period,
            totalQuestions = totalQuestions,
            totalTimeMs = totalTimeMs,
            averageTimeMs = averageTimeMs,
            fastestTimeMs = fastestTimeMs,
            slowestTimeMs = slowestTimeMs,
            periodBuckets = buckets,
            recentTrend = recentTrend
        )
    }

    private fun buildDailyBuckets(
        sessions: List<SessionEntity>,
        today: LocalDate,
        zoneId: ZoneId
    ): List<ChartBucket> {
        val grouped = sessions.groupBy {
            Instant.ofEpochMilli(it.startTimestampMs).atZone(zoneId).toLocalDate()
        }
        val dayFmt = DateTimeFormatter.ofPattern("dd MMM", Locale.US)
        return (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val items = grouped[date].orEmpty()
            val total = items.sumOf { it.durationMs }
            val avg = if (items.isNotEmpty()) total / items.size else 0L
            ChartBucket(
                label = if (offset == 0) "Today" else date.format(dayFmt),
                questionCount = items.size,
                averageTimeMs = avg,
                totalTimeMs = total
            )
        }
    }

    private fun buildWeeklyBuckets(
        sessions: List<SessionEntity>,
        today: LocalDate,
        zoneId: ZoneId
    ): List<ChartBucket> {
        val weekFields = WeekFields.ISO
        val grouped = sessions.groupBy {
            val date = Instant.ofEpochMilli(it.startTimestampMs).atZone(zoneId).toLocalDate()
            date.get(weekFields.weekBasedYear()) to date.get(weekFields.weekOfWeekBasedYear())
        }
        return (5 downTo 0).map { offset ->
            val refDate = today.minusWeeks(offset.toLong())
            val key = refDate.get(weekFields.weekBasedYear()) to refDate.get(weekFields.weekOfWeekBasedYear())
            val items = grouped[key].orEmpty()
            val total = items.sumOf { it.durationMs }
            val avg = if (items.isNotEmpty()) total / items.size else 0L
            ChartBucket(
                label = if (offset == 0) "This Wk" else "W${key.second}",
                questionCount = items.size,
                averageTimeMs = avg,
                totalTimeMs = total
            )
        }
    }

    private fun buildMonthlyBuckets(
        sessions: List<SessionEntity>,
        today: LocalDate,
        zoneId: ZoneId
    ): List<ChartBucket> {
        val monthFmt = DateTimeFormatter.ofPattern("MMM", Locale.US)
        val grouped = sessions.groupBy {
            val date = Instant.ofEpochMilli(it.startTimestampMs).atZone(zoneId).toLocalDate()
            date.year to date.monthValue
        }
        return (5 downTo 0).map { offset ->
            val refDate = today.minusMonths(offset.toLong())
            val key = refDate.year to refDate.monthValue
            val items = grouped[key].orEmpty()
            val total = items.sumOf { it.durationMs }
            val avg = if (items.isNotEmpty()) total / items.size else 0L
            ChartBucket(
                label = refDate.format(monthFmt),
                questionCount = items.size,
                averageTimeMs = avg,
                totalTimeMs = total
            )
        }
    }
}
