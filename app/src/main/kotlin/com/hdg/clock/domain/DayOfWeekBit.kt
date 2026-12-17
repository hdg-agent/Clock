package com.hdg.clock.domain

import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

private const val WEEKDAYS_MASK = 0b0011111
private const val WEEKENDS_MASK = 0b1100000
private const val EVERY_DAY_MASK = 0b1111111

object DayOfWeekBit {
    const val MONDAY = 1 shl 0
    const val TUESDAY = 1 shl 1
    const val WEDNESDAY = 1 shl 2
    const val THURSDAY = 1 shl 3
    const val FRIDAY = 1 shl 4
    const val SATURDAY = 1 shl 5
    const val SUNDAY = 1 shl 6

    fun toBit(dayOfWeek: DayOfWeek): Int = 1 shl (dayOfWeek.value - 1)

    fun isSet(mask: Int, dayOfWeek: DayOfWeek): Boolean = (mask and toBit(dayOfWeek)) != 0

    fun toggle(mask: Int, dayOfWeek: DayOfWeek): Int = mask xor toBit(dayOfWeek)

    fun isWeekdays(mask: Int): Boolean = mask == WEEKDAYS_MASK

    fun isWeekends(mask: Int): Boolean = mask == WEEKENDS_MASK

    fun isEveryDay(mask: Int): Boolean = mask == EVERY_DAY_MASK

    fun selectedDays(mask: Int): List<DayOfWeek> =
        DayOfWeek.entries.filter { isSet(mask, it) }

    fun shortNames(mask: Int, locale: Locale = Locale.getDefault()): String =
        selectedDays(mask).joinToString(", ") {
            it.getDisplayName(TextStyle.SHORT, locale)
        }
}
