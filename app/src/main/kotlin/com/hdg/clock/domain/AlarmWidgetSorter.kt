package com.hdg.clock.domain

import com.hdg.clock.data.local.AlarmEntity
import java.time.ZonedDateTime

private const val DEFAULT_WIDGET_ALARM_LIMIT = 4

object AlarmWidgetSorter {
    fun selectTopAlarms(
        alarms: List<AlarmEntity>,
        now: ZonedDateTime,
        limit: Int = DEFAULT_WIDGET_ALARM_LIMIT,
    ): List<AlarmEntity> {
        val enabled = alarms
            .filter { it.isEnabled }
            .sortedBy { alarm ->
                AlarmScheduleCalculator.calculateNextTrigger(
                    hour = alarm.hour,
                    minute = alarm.minute,
                    daysMask = alarm.daysMask,
                    now = now,
                ).toInstant().toEpochMilli()
            }

        val disabled = alarms
            .filterNot { it.isEnabled }
            .sortedWith(compareBy({ it.hour }, { it.minute }, { it.id }))

        return (enabled + disabled).take(limit)
    }

    fun selectAllSorted(
        alarms: List<AlarmEntity>,
        now: ZonedDateTime,
    ): List<AlarmEntity> = selectTopAlarms(alarms, now, Int.MAX_VALUE)
}
