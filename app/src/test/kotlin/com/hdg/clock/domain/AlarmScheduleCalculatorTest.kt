package com.hdg.clock.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmScheduleCalculatorTest {

    private val parisZone = ZoneId.of("Europe/Paris")

    @Test
    fun `one-time alarm later today triggers today`() {
        val now = ZonedDateTime.of(2026, 6, 15, 7, 30, 0, 0, parisZone) // Monday
        val trigger = AlarmScheduleCalculator.calculateNextTrigger(
            hour = 8,
            minute = 0,
            daysMask = 0,
            now = now,
        )
        assertEquals(ZonedDateTime.of(2026, 6, 15, 8, 0, 0, 0, parisZone), trigger)
    }

    @Test
    fun `one-time alarm at or before current minute triggers tomorrow`() {
        val now = ZonedDateTime.of(2026, 6, 15, 8, 0, 15, 0, parisZone)
        val trigger = AlarmScheduleCalculator.calculateNextTrigger(
            hour = 8,
            minute = 0,
            daysMask = 0,
            now = now,
        )
        assertEquals(ZonedDateTime.of(2026, 6, 16, 8, 0, 0, 0, parisZone), trigger)
    }

    @Test
    fun `recurring alarm skips past time today and picks next matching weekday`() {
        val now = ZonedDateTime.of(2026, 6, 15, 9, 0, 0, 0, parisZone) // Monday
        val mask = DayOfWeekBit.MONDAY or DayOfWeekBit.WEDNESDAY
        val trigger = AlarmScheduleCalculator.calculateNextTrigger(
            hour = 7,
            minute = 30,
            daysMask = mask,
            now = now,
        )
        assertEquals(ZonedDateTime.of(2026, 6, 17, 7, 30, 0, 0, parisZone), trigger)
    }

    @Test
    fun `recurring alarm on single past weekday rolls over to next week`() {
        val now = ZonedDateTime.of(2026, 6, 15, 9, 0, 0, 0, parisZone) // Monday
        val trigger = AlarmScheduleCalculator.calculateNextTrigger(
            hour = 7,
            minute = 30,
            daysMask = DayOfWeekBit.MONDAY,
            now = now,
        )
        assertEquals(ZonedDateTime.of(2026, 6, 22, 7, 30, 0, 0, parisZone), trigger)
    }

    @Test
    fun `timeUntil computes days hours and minutes`() {
        val now = ZonedDateTime.of(2026, 6, 15, 8, 0, 0, 0, parisZone)
        val trigger = ZonedDateTime.of(2026, 6, 16, 10, 45, 0, 0, parisZone)
        val diff = AlarmScheduleCalculator.timeUntil(now, trigger)
        assertEquals(TimeUntilAlarm(days = 1, hours = 2, minutes = 45), diff)
    }

    @Test
    fun `recurring alarm wraps from Sunday to Monday`() {
        val now = ZonedDateTime.of(2026, 6, 21, 20, 0, 0, 0, parisZone) // Sunday
        val trigger = AlarmScheduleCalculator.calculateNextTrigger(
            hour = 7,
            minute = 0,
            daysMask = DayOfWeekBit.MONDAY,
            now = now,
        )
        assertEquals(ZonedDateTime.of(2026, 6, 22, 7, 0, 0, 0, parisZone), trigger)
    }

    @Test
    fun `timeUntil clamps negative duration to zero`() {
        val now = ZonedDateTime.of(2026, 6, 15, 9, 0, 0, 0, parisZone)
        val pastTrigger = ZonedDateTime.of(2026, 6, 15, 8, 0, 0, 0, parisZone)
        assertEquals(
            TimeUntilAlarm(days = 0, hours = 0, minutes = 0),
            AlarmScheduleCalculator.timeUntil(now, pastTrigger),
        )
    }

    @Test
    fun `calculateNextTriggerAfterSkip skips imminent occurrence to next matching day`() {
        val now = ZonedDateTime.of(2026, 6, 15, 7, 50, 0, 0, parisZone) // Monday
        val mask = DayOfWeekBit.MONDAY or DayOfWeekBit.THURSDAY
        val nextAfterSkip = AlarmScheduleCalculator.calculateNextTriggerAfterSkip(
            hour = 8,
            minute = 0,
            daysMask = mask,
            now = now,
        )
        assertEquals(ZonedDateTime.of(2026, 6, 18, 8, 0, 0, 0, parisZone), nextAfterSkip)
    }
}
