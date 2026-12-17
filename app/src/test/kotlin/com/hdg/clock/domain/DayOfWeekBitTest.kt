package com.hdg.clock.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.util.Locale

class DayOfWeekBitTest {

    @Test
    fun `toBit and isSet map all seven days uniquely`() {
        DayOfWeek.entries.forEach { day ->
            val bit = DayOfWeekBit.toBit(day)
            assertTrue(DayOfWeekBit.isSet(bit, day))
            DayOfWeek.entries.filter { it != day }.forEach { other ->
                assertFalse(DayOfWeekBit.isSet(bit, other))
            }
        }
    }

    @Test
    fun `toggle adds and removes a day`() {
        var mask = 0
        mask = DayOfWeekBit.toggle(mask, DayOfWeek.WEDNESDAY)
        assertTrue(DayOfWeekBit.isSet(mask, DayOfWeek.WEDNESDAY))
        mask = DayOfWeekBit.toggle(mask, DayOfWeek.WEDNESDAY)
        assertEquals(0, mask)
    }

    @Test
    fun `preset mask helpers recognize weekdays weekends and every day`() {
        val weekdays = DayOfWeekBit.MONDAY or
            DayOfWeekBit.TUESDAY or
            DayOfWeekBit.WEDNESDAY or
            DayOfWeekBit.THURSDAY or
            DayOfWeekBit.FRIDAY
        val weekends = DayOfWeekBit.SATURDAY or DayOfWeekBit.SUNDAY
        val everyDay = weekdays or weekends

        assertTrue(DayOfWeekBit.isWeekdays(weekdays))
        assertFalse(DayOfWeekBit.isWeekends(weekdays))
        assertFalse(DayOfWeekBit.isEveryDay(weekdays))

        assertTrue(DayOfWeekBit.isWeekends(weekends))
        assertFalse(DayOfWeekBit.isWeekdays(weekends))

        assertTrue(DayOfWeekBit.isEveryDay(everyDay))
        assertEquals(DayOfWeek.entries, DayOfWeekBit.selectedDays(everyDay))
    }

    @Test
    fun `shortNames formats selected days in order`() {
        val mask = DayOfWeekBit.MONDAY or DayOfWeekBit.FRIDAY
        assertEquals("Mon, Fri", DayOfWeekBit.shortNames(mask, Locale.US))
    }
}
