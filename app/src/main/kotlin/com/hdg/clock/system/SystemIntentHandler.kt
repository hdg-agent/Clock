package com.hdg.clock.system

import android.content.Intent
import android.provider.AlarmClock
import com.hdg.clock.data.local.AlarmEntity
import com.hdg.clock.data.repository.AlarmRepository
import com.hdg.clock.data.repository.TimerRepository
import com.hdg.clock.domain.DayOfWeekBit
import com.hdg.clock.ui.navigation.ClockTab
import java.time.Clock
import java.time.DayOfWeek
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

private const val MAX_HOUR = 23
private const val MAX_MINUTE = 59
private const val MILLIS_PER_SECOND = 1000L

@Singleton
class SystemIntentHandler @Inject constructor(
    private val alarmRepository: AlarmRepository,
    private val timerRepository: TimerRepository,
    private val clock: Clock,
) {
    suspend fun handle(intent: Intent?): ClockTab? {
        if (intent == null) return null
        return when (intent.action) {
            AlarmClock.ACTION_SHOW_ALARMS -> ClockTab.ALARM
            AlarmClock.ACTION_SHOW_TIMERS -> ClockTab.TIMER
            AlarmClock.ACTION_SET_ALARM -> {
                handleSetAlarm(intent)
                ClockTab.ALARM
            }
            AlarmClock.ACTION_SET_TIMER -> {
                handleSetTimer(intent)
                ClockTab.TIMER
            }
            AlarmClock.ACTION_DISMISS_TIMER -> {
                timerRepository.dismissAllFinished()
                ClockTab.TIMER
            }
            AlarmClock.ACTION_DISMISS_ALARM -> ClockTab.ALARM
            else -> intent.getStringExtra(AlarmScheduler.EXTRA_OPEN_TAB)
                ?.let { ClockTab.fromLaunchExtra(it) }
        }
    }

    private suspend fun handleSetAlarm(intent: Intent) {
        val skipUi = intent.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false)
        if (!skipUi || !intent.hasExtra(AlarmClock.EXTRA_HOUR)) return

        val hour = intent.getIntExtra(AlarmClock.EXTRA_HOUR, 0).coerceIn(0, MAX_HOUR)
        val minute = intent.getIntExtra(AlarmClock.EXTRA_MINUTES, 0).coerceIn(0, MAX_MINUTE)
        val label = intent.getStringExtra(AlarmClock.EXTRA_MESSAGE).orEmpty()
        val vibrate = intent.getBooleanExtra(AlarmClock.EXTRA_VIBRATE, true)
        val days = intent.getIntegerArrayListExtra(AlarmClock.EXTRA_DAYS)
            ?: intent.getIntArrayExtra(AlarmClock.EXTRA_DAYS)?.toList()
        val daysMask = days.orEmpty().fold(0) { mask, calDay ->
            val dayOfWeek = calendarDayToDayOfWeek(calDay)
            if (dayOfWeek != null) mask or DayOfWeekBit.toBit(dayOfWeek) else mask
        }

        alarmRepository.saveAlarm(
            AlarmEntity(
                hour = hour,
                minute = minute,
                daysMask = daysMask,
                isEnabled = true,
                label = label,
                soundUri = null,
                soundTitle = "",
                vibrate = vibrate,
                oneShot = daysMask == 0,
                createdAt = clock.millis(),
            ),
        )
    }

    private suspend fun handleSetTimer(intent: Intent) {
        val skipUi = intent.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, false)
        val lengthSeconds = intent.getIntExtra(AlarmClock.EXTRA_LENGTH, -1)
        if (!skipUi || lengthSeconds <= 0) return

        val label = intent.getStringExtra(AlarmClock.EXTRA_MESSAGE).orEmpty()
        timerRepository.createTimer(
            durationMillis = lengthSeconds * MILLIS_PER_SECOND,
            label = label,
            oneShot = true,
            startImmediately = true,
        )
    }

    private fun calendarDayToDayOfWeek(calendarDay: Int): DayOfWeek? {
        return when (calendarDay) {
            Calendar.MONDAY -> DayOfWeek.MONDAY
            Calendar.TUESDAY -> DayOfWeek.TUESDAY
            Calendar.WEDNESDAY -> DayOfWeek.WEDNESDAY
            Calendar.THURSDAY -> DayOfWeek.THURSDAY
            Calendar.FRIDAY -> DayOfWeek.FRIDAY
            Calendar.SATURDAY -> DayOfWeek.SATURDAY
            Calendar.SUNDAY -> DayOfWeek.SUNDAY
            else -> null
        }
    }
}
