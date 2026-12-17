package com.hdg.clock.system.receiver

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.hdg.clock.MainActivity
import com.hdg.clock.R
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.repository.AlarmRepository
import com.hdg.clock.domain.TimeFormatters
import com.hdg.clock.system.AlarmScheduler
import com.hdg.clock.system.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val REQUEST_CODE_OPEN_OFFSET = 60_000
private const val REQUEST_CODE_SKIP_OFFSET = 70_000

@AndroidEntryPoint
class UpcomingAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var preferences: ClockPreferences
    @Inject lateinit var notificationManager: NotificationManager

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        if (alarmId == -1) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    return@launch
                }
                val alarm = alarmRepository.getAlarm(alarmId) ?: return@launch
                if (!alarm.isEnabled) return@launch

                val prefs = preferences.settings.first()
                val use24Hour = prefs.use24HourFormat ?: DateFormat.is24HourFormat(context)
                val timeText = TimeFormatters.formatAlarmTime(alarm.hour, alarm.minute, use24Hour)
                val contentText = if (alarm.label.isNotBlank()) {
                    "$timeText • ${alarm.label}"
                } else {
                    timeText
                }

                val openIntent = PendingIntent.getActivity(
                    context,
                    alarmId + REQUEST_CODE_OPEN_OFFSET,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(AlarmScheduler.EXTRA_OPEN_TAB, AlarmScheduler.TAB_ALARM)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                val skipIntent = PendingIntent.getBroadcast(
                    context,
                    alarmId + REQUEST_CODE_SKIP_OFFSET,
                    Intent(context, AlarmActionReceiver::class.java).apply {
                        action = AlarmActionReceiver.ACTION_SKIP_UPCOMING
                        putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val notification = NotificationCompat.Builder(
                    context,
                    NotificationHelper.CHANNEL_ALARM_UPCOMING,
                )
                    .setSmallIcon(R.drawable.ic_alarm_vector)
                    .setContentTitle(context.getString(R.string.upcoming_alarm))
                    .setContentText(contentText)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setContentIntent(openIntent)
                    .addAction(0, context.getString(R.string.skip_alarm), skipIntent)
                    .setAutoCancel(true)
                    .build()

                notificationManager.notify(
                    NotificationHelper.UPCOMING_ALARM_TAG,
                    alarmId,
                    notification,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
