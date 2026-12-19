package com.hdg.clock.domain

import com.hdg.clock.data.local.AlarmEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmWidgetSorterTest {

    private val parisZone = ZoneId.of("Europe/Paris")

    private fun alarm(
        id: Int,
        hour: Int,
        minute: Int,
        enabled: Boolean,
        daysMask: Int = 0,
    ): AlarmEntity {
        return AlarmEntity(
            id = id,
            hour = hour,
            minute = minute,
            daysMask = daysMask,
            isEnabled = enabled,
            label = "Alarm $id",
            soundUri = null,
            soundTitle = "",
            vibrate = true,
            oneShot = false,
            createdAt = 0L,
        )
    }

    @Test
    fun `selectTopAlarms puts soonest enabled alarms first, then disabled alarms, capped at limit`() {
        val now = ZonedDateTime.of(2026, 6, 15, 8, 0, 0, 0, parisZone) // Monday 08:00
        val alarms = listOf(
            alarm(id = 1, hour = 6, minute = 0, enabled = false), // disabled, earliest hour
            alarm(id = 2, hour = 7, minute = 0, enabled = true), // enabled, triggers tomorrow 07:00
            alarm(id = 3, hour = 9, minute = 30, enabled = true), // enabled, triggers today 09:30
            alarm(id = 4, hour = 22, minute = 0, enabled = true), // enabled, triggers today 22:00
            alarm(id = 5, hour = 10, minute = 0, enabled = false), // disabled
        )

        val selected = AlarmWidgetSorter.selectTopAlarms(alarms, now, limit = 4)
        assertEquals(listOf(3, 4, 2, 1), selected.map { it.id })
    }

    @Test
    fun `selectAllSorted returns every alarm in priority order beyond four items`() {
        val now = ZonedDateTime.of(2026, 6, 15, 8, 0, 0, 0, parisZone) // Monday 08:00
        val alarms = listOf(
            alarm(id = 1, hour = 6, minute = 0, enabled = false),
            alarm(id = 2, hour = 7, minute = 0, enabled = true),
            alarm(id = 3, hour = 9, minute = 30, enabled = true),
            alarm(id = 4, hour = 22, minute = 0, enabled = true),
            alarm(id = 5, hour = 10, minute = 0, enabled = false),
            alarm(id = 6, hour = 12, minute = 15, enabled = true),
        )

        val sorted = AlarmWidgetSorter.selectAllSorted(alarms, now)
        assertEquals(listOf(3, 6, 4, 2, 1, 5), sorted.map { it.id })
    }
}
