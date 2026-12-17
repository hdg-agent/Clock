package com.hdg.clock.domain

import java.time.Duration
import java.time.ZonedDateTime

private const val DAYS_IN_WEEK = 7
private const val MINUTES_PER_HOUR = 60L

data class TimeUntilAlarm(
    val days: Long,
    val hours: Long,
    val minutes: Long,
)

object AlarmScheduleCalculator {
    fun calculateNextTrigger(
        hour: Int,
        minute: Int,
        daysMask: Int,
        now: ZonedDateTime,
    ): ZonedDateTime {
        val candidateToday = now
            .withHour(hour)
            .withMinute(minute)
            .withSecond(0)
            .withNano(0)

        if (daysMask == 0) {
            return if (candidateToday.isAfter(now)) {
                candidateToday
            } else {
                candidateToday.plusDays(1)
            }
        }

        for (offset in 0L..DAYS_IN_WEEK.toLong()) {
            val candidate = candidateToday.plusDays(offset)
            if (DayOfWeekBit.isSet(daysMask, candidate.dayOfWeek) && candidate.isAfter(now)) {
                return candidate
            }
        }

        return candidateToday.plusDays(1)
    }

    fun calculateNextTriggerAfterSkip(
        hour: Int,
        minute: Int,
        daysMask: Int,
        now: ZonedDateTime,
    ): ZonedDateTime? {
        if (daysMask == 0) return null
        val imminent = calculateNextTrigger(hour, minute, daysMask, now)
        return calculateNextTrigger(hour, minute, daysMask, imminent)
    }

    fun timeUntil(now: ZonedDateTime, trigger: ZonedDateTime): TimeUntilAlarm {
        val totalMinutes = Duration.between(now, trigger)
            .toMinutes()
            .coerceAtLeast(0L)
        val totalHours = totalMinutes / MINUTES_PER_HOUR
        val days = totalHours / HOURS_PER_DAY
        val hours = totalHours % HOURS_PER_DAY
        val minutes = totalMinutes % MINUTES_PER_HOUR
        return TimeUntilAlarm(days = days, hours = hours, minutes = minutes)
    }

    private const val HOURS_PER_DAY = 24L
}
