package com.hdg.clock.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.hdg.clock.MainActivity
import com.hdg.clock.data.local.AlarmEntity
import com.hdg.clock.domain.AlarmScheduleCalculator
import com.hdg.clock.system.receiver.AlarmReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val alarmManager: AlarmManager,
    private val clock: Clock,
) {
    fun schedule(alarm: AlarmEntity): Long? {
        if (!alarm.isEnabled) {
            cancel(alarm.id)
            return null
        }
        val now = ZonedDateTime.now(clock)
        val triggerTimeMillis = AlarmScheduleCalculator
            .calculateNextTrigger(alarm.hour, alarm.minute, alarm.daysMask, now)
            .toInstant()
            .toEpochMilli()

        return scheduleAt(alarm.id, triggerTimeMillis)
    }

    fun scheduleSnooze(alarmId: Int, snoozeMinutes: Int): Long? {
        val triggerTimeMillis = ZonedDateTime.now(clock)
            .plusMinutes(snoozeMinutes.toLong())
            .toInstant()
            .toEpochMilli()
        return scheduleAt(alarmId, triggerTimeMillis)
    }

    fun cancel(alarmId: Int) {
        alarmManager.cancel(createAlarmPendingIntent(alarmId))
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun nextScheduledAlarmTimeMillis(): Long? = alarmManager.nextAlarmClock?.triggerTime

    private fun scheduleAt(alarmId: Int, triggerTimeMillis: Long): Long? {
        if (!canScheduleExactAlarms()) return null

        val showIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_OPEN_TAB, TAB_ALARM)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            alarmId,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerTimeMillis, showPendingIntent)
        return try {
            alarmManager.setAlarmClock(alarmClockInfo, createAlarmPendingIntent(alarmId))
            triggerTimeMillis
        } catch (_: SecurityException) {
            null
        }
    }

    private fun createAlarmPendingIntent(alarmId: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val TAB_ALARM = "alarm"
        const val TAB_TIMER = "timer"
        const val TAB_STOPWATCH = "stopwatch"
    }
}
