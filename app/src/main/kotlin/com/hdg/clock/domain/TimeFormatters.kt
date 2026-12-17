package com.hdg.clock.domain

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MILLIS_PER_SECOND = 1000L
private const val MILLIS_PER_CENTISECOND = 10L
private const val CENTISECONDS_PER_SECOND = 100L
private const val SECONDS_PER_MINUTE = 60L
private const val MINUTES_PER_HOUR = 60L

object TimeFormatters {
    private val formatter24H = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val formatter12H = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

    fun formatAlarmTime(
        hour: Int,
        minute: Int,
        use24HourFormat: Boolean,
        locale: Locale = Locale.getDefault(),
    ): String {
        val time = LocalTime.of(hour, minute)
        val pattern = if (use24HourFormat) "HH:mm" else "h:mm a"
        val formatter = if (locale == Locale.getDefault()) {
            if (use24HourFormat) formatter24H else formatter12H
        } else {
            DateTimeFormatter.ofPattern(pattern, locale)
        }
        return time.format(formatter)
    }

    fun formatTimerDuration(millis: Long): String {
        val clamped = millis.coerceAtLeast(0L)
        val totalSeconds = (clamped + MILLIS_PER_SECOND - 1L) / MILLIS_PER_SECOND
        val hours = totalSeconds / (SECONDS_PER_MINUTE * MINUTES_PER_HOUR)
        val minutes = (totalSeconds / SECONDS_PER_MINUTE) % MINUTES_PER_HOUR
        val seconds = totalSeconds % SECONDS_PER_MINUTE

        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatStopwatch(millis: Long): String {
        val clamped = millis.coerceAtLeast(0L)
        val totalCentiseconds = clamped / MILLIS_PER_CENTISECOND
        val centiseconds = totalCentiseconds % CENTISECONDS_PER_SECOND
        val totalSeconds = totalCentiseconds / CENTISECONDS_PER_SECOND
        val seconds = totalSeconds % SECONDS_PER_MINUTE
        val totalMinutes = totalSeconds / SECONDS_PER_MINUTE
        val minutes = totalMinutes % MINUTES_PER_HOUR
        val hours = totalMinutes / MINUTES_PER_HOUR

        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d.%02d", hours, minutes, seconds, centiseconds)
        } else {
            String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centiseconds)
        }
    }
}
