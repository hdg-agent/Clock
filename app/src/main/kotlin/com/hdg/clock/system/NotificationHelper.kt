package com.hdg.clock.system

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.hdg.clock.MainActivity
import com.hdg.clock.R
import com.hdg.clock.data.local.AlarmEntity
import com.hdg.clock.data.local.TimerEntity
import com.hdg.clock.domain.TimeFormatters
import com.hdg.clock.system.receiver.AlarmActionReceiver
import com.hdg.clock.system.receiver.StopwatchActionReceiver
import com.hdg.clock.system.receiver.TimerActionReceiver
import com.hdg.clock.ui.alarm.AlarmRingingActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val notificationManager: NotificationManager,
) {
    fun createNotificationChannels() {
        val channels = listOf(
            NotificationChannel(
                CHANNEL_ALARM_ACTIVE,
                context.getString(R.string.channel_alarm_active),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                setBypassDnd(true)
                setSound(null, null)
            },
            NotificationChannel(
                CHANNEL_ALARM_MISSED,
                context.getString(R.string.channel_alarm_missed),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                setSound(null, null)
            },
            NotificationChannel(
                CHANNEL_TIMER_RUNNING,
                context.getString(R.string.channel_timer_running),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setSound(null, null)
            },
            NotificationChannel(
                CHANNEL_TIMER_FINISHED,
                context.getString(R.string.channel_timer_finished),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                setBypassDnd(true)
                setSound(null, null)
            },
            NotificationChannel(
                CHANNEL_STOPWATCH,
                context.getString(R.string.channel_stopwatch),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setSound(null, null)
            },
            NotificationChannel(
                CHANNEL_ALARM_UPCOMING,
                context.getString(R.string.channel_alarm_upcoming),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                setSound(null, null)
            },
        )
        notificationManager.createNotificationChannels(channels)
    }

    fun buildActiveAlarmNotification(alarm: AlarmEntity, use24Hour: Boolean): Notification {
        val title = alarm.label.ifBlank { context.getString(R.string.alarm_default_label) }
        val timeText = TimeFormatters.formatAlarmTime(alarm.hour, alarm.minute, use24Hour)
        val fullScreenIntent = Intent(context, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            alarm.id,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val dismissIntent = alarmActionPendingIntent(AlarmActionReceiver.ACTION_DISMISS, alarm.id)
        val snoozeIntent = alarmActionPendingIntent(AlarmActionReceiver.ACTION_SNOOZE, alarm.id)

        return NotificationCompat.Builder(context, CHANNEL_ALARM_ACTIVE)
            .setSmallIcon(R.drawable.ic_alarm_vector)
            .setContentTitle(title)
            .setContentText(timeText)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(0, context.getString(R.string.snooze), snoozeIntent)
            .addAction(0, context.getString(R.string.dismiss), dismissIntent)
            .setOngoing(true)
            .build()
    }

    fun postMissedAlarmNotification(alarm: AlarmEntity, use24Hour: Boolean, replaced: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val timeText = TimeFormatters.formatAlarmTime(alarm.hour, alarm.minute, use24Hour)
        val message = context.getString(
            if (replaced) R.string.alarm_replaced else R.string.alarm_timed_out,
        )
        val openAppIntent = openTabPendingIntent(AlarmScheduler.TAB_ALARM, REQUEST_OPEN_ALARM)
        val notification = NotificationCompat.Builder(context, CHANNEL_ALARM_MISSED)
            .setSmallIcon(R.drawable.ic_alarm_off_vector)
            .setContentTitle(context.getString(R.string.missed_alarm))
            .setContentText("$timeText — $message")
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(MISSED_ALARM_TAG, alarm.id, notification)
    }

    fun buildTimerNotification(runningTimers: List<TimerEntity>, finishedTimers: List<TimerEntity>): Notification {
        val openIntent = openTabPendingIntent(AlarmScheduler.TAB_TIMER, REQUEST_OPEN_TIMER)
        val primaryFinished = finishedTimers.firstOrNull()
        if (primaryFinished != null) {
            val title = primaryFinished.label.ifBlank { context.getString(R.string.timer_default_label) }
            val dismissIntent = timerActionPendingIntent(
                TimerActionReceiver.ACTION_DISMISS,
                primaryFinished.id,
            )
            val addMinuteIntent = timerActionPendingIntent(
                TimerActionReceiver.ACTION_ADD_MINUTE,
                primaryFinished.id,
            )
            return NotificationCompat.Builder(context, CHANNEL_TIMER_FINISHED)
                .setSmallIcon(R.drawable.ic_hourglass_vector)
                .setContentTitle(title)
                .setContentText(context.getString(R.string.timer_finished))
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(openIntent)
                .addAction(0, context.getString(R.string.add_one_minute), addMinuteIntent)
                .addAction(0, context.getString(R.string.dismiss), dismissIntent)
                .setOngoing(true)
                .build()
        }

        val primary = runningTimers.firstOrNull()
        val title = primary?.label?.ifBlank { context.getString(R.string.timer_running) }
            ?: context.getString(R.string.timer_running)
        val remainingText = primary?.let { TimeFormatters.formatTimerDuration(it.remainingMillis) } ?: ""
        val builder = NotificationCompat.Builder(context, CHANNEL_TIMER_RUNNING)
            .setSmallIcon(R.drawable.ic_hourglass_vector)
            .setContentTitle(title)
            .setContentText(remainingText)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .setOngoing(true)

        if (primary != null) {
            builder.addAction(
                0,
                context.getString(R.string.pause),
                timerActionPendingIntent(TimerActionReceiver.ACTION_PAUSE, primary.id),
            )
            builder.addAction(
                0,
                context.getString(R.string.add_one_minute),
                timerActionPendingIntent(TimerActionReceiver.ACTION_ADD_MINUTE, primary.id),
            )
        }
        return builder.build()
    }

    fun buildStopwatchNotification(elapsedMillis: Long, isRunning: Boolean): Notification {
        val openIntent = openTabPendingIntent(AlarmScheduler.TAB_STOPWATCH, REQUEST_OPEN_STOPWATCH)
        val formatted = TimeFormatters.formatStopwatch(elapsedMillis)
        val toggleAction = if (isRunning) {
            NotificationCompat.Action(
                0,
                context.getString(R.string.pause),
                stopwatchActionPendingIntent(StopwatchActionReceiver.ACTION_TOGGLE, REQUEST_SW_TOGGLE),
            )
        } else {
            NotificationCompat.Action(
                0,
                context.getString(R.string.resume),
                stopwatchActionPendingIntent(StopwatchActionReceiver.ACTION_TOGGLE, REQUEST_SW_TOGGLE),
            )
        }
        val lapAction = NotificationCompat.Action(
            0,
            context.getString(R.string.lap),
            stopwatchActionPendingIntent(StopwatchActionReceiver.ACTION_LAP, REQUEST_SW_LAP),
        )

        return NotificationCompat.Builder(context, CHANNEL_STOPWATCH)
            .setSmallIcon(R.drawable.ic_stopwatch_vector)
            .setContentTitle(
                context.getString(
                    if (isRunning) R.string.stopwatch_running else R.string.stopwatch_paused,
                ),
            )
            .setContentText(formatted)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(toggleAction)
            .addAction(lapAction)
            .setOngoing(isRunning)
            .build()
    }

    private fun openTabPendingIntent(tab: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_OPEN_TAB, tab)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun alarmActionPendingIntent(action: String, alarmId: Int): PendingIntent {
        val intent = Intent(context, AlarmActionReceiver::class.java).apply {
            this.action = action
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }
        val reqCode = alarmId * ACTION_OFFSET + action.hashCode()
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun timerActionPendingIntent(action: String, timerId: Int): PendingIntent {
        val intent = Intent(context, TimerActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_TIMER_ID, timerId)
        }
        val reqCode = timerId * ACTION_OFFSET + action.hashCode()
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun stopwatchActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, StopwatchActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val CHANNEL_ALARM_ACTIVE = "alarm_active"
        const val CHANNEL_ALARM_MISSED = "alarm_missed"
        const val CHANNEL_ALARM_UPCOMING = "alarm_upcoming"
        const val CHANNEL_TIMER_RUNNING = "timer_running"
        const val CHANNEL_TIMER_FINISHED = "timer_finished"
        const val CHANNEL_STOPWATCH = "stopwatch_running"

        const val NOTIFICATION_ALARM_ID = 1001
        const val NOTIFICATION_TIMER_ID = 1002
        const val NOTIFICATION_STOPWATCH_ID = 1003

        const val EXTRA_TIMER_ID = "extra_timer_id"
        const val UPCOMING_ALARM_TAG = "upcoming_alarm"
        private const val MISSED_ALARM_TAG = "missed_alarm"
        private const val ACTION_OFFSET = 31
        private const val REQUEST_OPEN_ALARM = 2001
        private const val REQUEST_OPEN_TIMER = 2002
        private const val REQUEST_OPEN_STOPWATCH = 2003
        private const val REQUEST_SW_TOGGLE = 2004
        private const val REQUEST_SW_LAP = 2005
    }
}
