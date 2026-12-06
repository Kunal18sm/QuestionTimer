package com.questiontimer.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object TimeFormatter {

    private val isoDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)

    private val displayDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)

    private val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM", Locale.US)

    private val clockTime24Formatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)

    private val clockTime12Formatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.US)

    fun formatIsoDate(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val localDate = Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate()
        return localDate.format(isoDateFormatter)
    }

    fun formatDisplayDate(isoDate: String): String {
        return runCatching {
            LocalDate.parse(isoDate, isoDateFormatter).format(displayDateFormatter)
        }.getOrDefault(isoDate)
    }

    fun formatShortDate(date: LocalDate): String = date.format(shortDateFormatter)

    fun formatClockTime(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val time = Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalTime()
        return time.format(clockTime24Formatter)
    }

    fun formatClockTime12h(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val time = Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalTime()
        return time.format(clockTime12Formatter)
    }

    fun formatDayOfWeek(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val day = Instant.ofEpochMilli(epochMs).atZone(zoneId).dayOfWeek
        return day.getDisplayName(TextStyle.FULL, Locale.US)
    }

    /**
     * Live stopwatch display for floating pill: MM:SS.d (or H:MM:SS when >= 1 hour).
     */
    fun formatStopwatch(durationMs: Long): String {
        val safeMs = durationMs.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val tenths = (safeMs % 1000L) / 100L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
        }
    }

    /**
     * Compact readable duration for cards, charts, and history rows.
     */
    fun formatDurationReadable(durationMs: Long): String {
        val safeMs = durationMs.coerceAtLeast(0L)
        if (safeMs < 1000L) {
            return String.format(Locale.US, "0.%ds", safeMs / 100L)
        }
        val totalSeconds = safeMs / 1000L
        val tenths = (safeMs % 1000L) / 100L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L

        return when {
            hours > 0 -> String.format(Locale.US, "%dh %02dm %02ds", hours, minutes, seconds)
            minutes > 0 -> String.format(Locale.US, "%dm %02ds", minutes, seconds)
            else -> String.format(Locale.US, "%d.%ds", seconds, tenths)
        }
    }
}
