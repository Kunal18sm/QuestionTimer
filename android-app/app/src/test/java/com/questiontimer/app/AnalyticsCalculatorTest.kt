package com.questiontimer.app

import com.questiontimer.app.data.local.SessionEntity
import com.questiontimer.app.model.StatsPeriod
import com.questiontimer.app.util.AnalyticsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class AnalyticsCalculatorTest {

    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 6)

    private fun makeSession(
        id: Long,
        number: Int,
        date: LocalDate,
        durationMs: Long
    ): SessionEntity {
        val start = ZonedDateTime.of(date.year, date.monthValue, date.dayOfMonth, 10, 0, 0, 0, zone)
            .toInstant()
            .toEpochMilli()
        return SessionEntity(
            id = id,
            sessionNumber = number,
            startDate = date.toString(),
            startTime = "10:00:00",
            endTime = "10:00:30",
            dayOfWeek = "Sunday",
            startTimestampMs = start,
            endTimestampMs = start + durationMs,
            durationMs = durationMs
        )
    }

    @Test
    fun computeDashboardStats_emptyList_returnsZerosAndNullExtremes() {
        val stats = AnalyticsCalculator.computeDashboardStats(emptyList(), today, zone)
        assertEquals(0, stats.totalQuestions)
        assertEquals(0L, stats.totalTimeMs)
        assertEquals(0L, stats.averageTimeMs)
        assertNull(stats.fastestTimeMs)
        assertNull(stats.slowestTimeMs)
        assertEquals(0, stats.todayQuestions)
    }

    @Test
    fun computeDashboardStats_calculatesTotalsAveragesFastestSlowestAndToday() {
        val sessions = listOf(
            makeSession(1, 1, today, 10_000L),
            makeSession(2, 2, today, 30_000L),
            makeSession(3, 3, today.minusDays(1), 50_000L)
        )
        val stats = AnalyticsCalculator.computeDashboardStats(sessions, today, zone)
        assertEquals(3, stats.totalQuestions)
        assertEquals(90_000L, stats.totalTimeMs)
        assertEquals(30_000L, stats.averageTimeMs)
        assertEquals(10_000L, stats.fastestTimeMs)
        assertEquals(50_000L, stats.slowestTimeMs)
        assertEquals(2, stats.todayQuestions)
        assertEquals(40_000L, stats.todayTotalTimeMs)
        assertEquals(20_000L, stats.todayAverageTimeMs)
    }

    @Test
    fun computeStatistics_dailyBucketsAndTrend_areAccurate() {
        val sessionsAsc = listOf(
            makeSession(1, 1, today.minusDays(2), 20_000L),
            makeSession(2, 2, today, 40_000L),
            makeSession(3, 3, today, 60_000L)
        )
        val stats = AnalyticsCalculator.computeStatistics(sessionsAsc, StatsPeriod.DAILY, today, zone)
        assertEquals(7, stats.periodBuckets.size)
        val todayBucket = stats.periodBuckets.last()
        assertEquals("Today", todayBucket.label)
        assertEquals(2, todayBucket.questionCount)
        assertEquals(50_000L, todayBucket.averageTimeMs)
        assertEquals(3, stats.recentTrend.size)
        assertEquals("#3", stats.recentTrend.last().label)
    }
}
