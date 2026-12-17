package com.hdg.clock.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class TimeFormattersTest {

    @Test
    fun `formatAlarmTime supports 24h and 12h formats`() {
        assertEquals("07:05", TimeFormatters.formatAlarmTime(7, 5, use24HourFormat = true, Locale.US))
        assertEquals("7:05 AM", TimeFormatters.formatAlarmTime(7, 5, use24HourFormat = false, Locale.US))
        assertEquals("19:30", TimeFormatters.formatAlarmTime(19, 30, use24HourFormat = true, Locale.US))
        assertEquals("7:30 PM", TimeFormatters.formatAlarmTime(19, 30, use24HourFormat = false, Locale.US))
    }

    @Test
    fun `formatTimerDuration formats minutes and hours`() {
        assertEquals("00:00", TimeFormatters.formatTimerDuration(0L))
        assertEquals("00:05", TimeFormatters.formatTimerDuration(4_200L))
        assertEquals("01:05", TimeFormatters.formatTimerDuration(65_000L))
        assertEquals("1:01:05", TimeFormatters.formatTimerDuration(3_665_000L))
    }

    @Test
    fun `formatStopwatch formats centiseconds and hours`() {
        assertEquals("00:00.00", TimeFormatters.formatStopwatch(0L))
        assertEquals("01:02.34", TimeFormatters.formatStopwatch(62_345L))
        assertEquals("1:01:02.05", TimeFormatters.formatStopwatch(3_662_050L))
    }
}
