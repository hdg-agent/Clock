package com.hdg.clock.system

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.AlarmClock
import androidx.core.app.AlarmManagerCompat
import com.hdg.clock.MainActivity
import com.hdg.clock.data.local.AlarmEntity
import com.hdg.clock.domain.AlarmScheduleCalculator
import com.hdg.clock.system.receiver.AlarmReceiver
import com.hdg.clock.system.receiver.UpcomingAlarmReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

private const val UPCOMING_LEAD_MILLIS = 15L * 60L * 1000L
private const val MIN_UPCOMING_DELAY_MILLIS = 2L * 60L * 1000L
private const val IMMEDIATE_UPCOMING_OFFSET_MILLIS = 500L

@Singleton
class AlarmScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val alarmManager: AlarmManager,
    private val notificationManager: NotificationManager,
    private val clock: Clock,
) {
    fun schedule(alarm: AlarmEntity): Long? {
        if (!alarm.isEnabled) {
            cancel(alarm.id)
            return null
        }
        val now = ZonedDateTime.now(clock.withZone(ZoneId.systemDefault()))
        val triggerTimeMillis = AlarmScheduleCalculator
            .calculateNextTrigger(alarm.hour, alarm.minute, alarm.daysMask, now)
            .toInstant()
            .toEpochMilli()

        return scheduleAt(alarm.id, triggerTimeMillis)
    }

    fun scheduleAfterSkip(alarm: AlarmEntity): Long? {
        cancel(alarm.id)
        if (!alarm.isEnabled || alarm.daysMask == 0) return null
        val now = ZonedDateTime.now(clock.withZone(ZoneId.systemDefault()))
        val nextTrigger = AlarmScheduleCalculator
            .calculateNextTriggerAfterSkip(alarm.hour, alarm.minute, alarm.daysMask, now)
            ?: return null
        return scheduleAt(alarm.id, nextTrigger.toInstant().toEpochMilli())
    }

    fun scheduleSnooze(alarmId: Int, snoozeMinutes: Int): Long? {
        val triggerTimeMillis = ZonedDateTime.now(clock.withZone(ZoneId.systemDefault()))
            .plusMinutes(snoozeMinutes.toLong())
            .toInstant()
            .toEpochMilli()
        return scheduleAt(alarmId, triggerTimeMillis)
    }

    fun cancel(alarmId: Int) {
        alarmManager.cancel(createAlarmPendingIntent(alarmId))
        alarmManager.cancel(createUpcomingPendingIntent(alarmId))
        notificationManager.cancel(NotificationHelper.UPCOMING_ALARM_TAG, alarmId)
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
        val showIntent = Intent(context, MainActivity::class.java).apply {
            action = AlarmClock.ACTION_SHOW_ALARMS
            putExtra(EXTRA_OPEN_TAB, TAB_ALARM)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            alarmId,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return try {
            AlarmManagerCompat.setAlarmClock(
                alarmManager,
                triggerTimeMillis,
                showPendingIntent,
                createAlarmPendingIntent(alarmId),
            )
            scheduleUpcomingNotice(alarmId, triggerTimeMillis)
            triggerTimeMillis
        } catch (_: SecurityException) {
            null
        }
    }

    private fun scheduleUpcomingNotice(alarmId: Int, triggerTimeMillis: Long) {
        val nowMillis = clock.millis()
        val remaining = triggerTimeMillis - nowMillis
        if (remaining <= MIN_UPCOMING_DELAY_MILLIS) return
        val noticeTime = maxOf(
            nowMillis + IMMEDIATE_UPCOMING_OFFSET_MILLIS,
            triggerTimeMillis - UPCOMING_LEAD_MILLIS,
        )
        AlarmManagerCompat.setExactAndAllowWhileIdle(
            alarmManager,
            AlarmManager.RTC_WAKEUP,
            noticeTime,
            createUpcomingPendingIntent(alarmId),
        )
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

    private fun createUpcomingPendingIntent(alarmId: Int): PendingIntent {
        val intent = Intent(context, UpcomingAlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            context,
            alarmId + UPCOMING_REQUEST_OFFSET,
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
        private const val UPCOMING_REQUEST_OFFSET = 50_000
    }
}
