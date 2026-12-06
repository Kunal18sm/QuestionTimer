package com.questiontimer.app

import com.questiontimer.app.util.TimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TimeFormatterTest {

    @Test
    fun formatStopwatch_formatsSubHourAndHoursCorrectly() {
        assertEquals("00:00.0", TimeFormatter.formatStopwatch(0L))
        assertEquals("00:42.3", TimeFormatter.formatStopwatch(42_350L))
        assertEquals("02:05.9", TimeFormatter.formatStopwatch(125_900L))
        assertEquals("1:01:05", TimeFormatter.formatStopwatch(3_665_200L))
    }

    @Test
    fun formatDurationReadable_formatsSecondsMinutesHours() {
        assertEquals("0.5s", TimeFormatter.formatDurationReadable(500L))
        assertEquals("18.4s", TimeFormatter.formatDurationReadable(18_420L))
        assertEquals("1m 15s", TimeFormatter.formatDurationReadable(75_000L))
        assertEquals("1h 02m 03s", TimeFormatter.formatDurationReadable(3_723_000L))
    }

    @Test
    fun formatIsoDateAndClockTime_respectsZone() {
        val zone = ZoneId.of("UTC")
        val epoch = ZonedDateTime.of(2026, 12, 6, 14, 5, 9, 0, zone).toInstant().toEpochMilli()
        assertEquals("2026-12-06", TimeFormatter.formatIsoDate(epoch, zone))
        assertEquals("14:05:09", TimeFormatter.formatClockTime(epoch, zone))
        assertEquals("Sunday", TimeFormatter.formatDayOfWeek(epoch, zone))
    }
}
