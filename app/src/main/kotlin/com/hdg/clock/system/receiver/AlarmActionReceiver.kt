package com.hdg.clock.system.receiver

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.repository.AlarmRepository
import com.hdg.clock.system.AlarmScheduler
import com.hdg.clock.system.NotificationHelper
import com.hdg.clock.system.service.AlarmService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmActionReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmRepository: AlarmRepository
    @Inject lateinit var preferences: ClockPreferences
    @Inject lateinit var notificationManager: NotificationManager

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        if (alarmId == -1) return

        notificationManager.cancel(NotificationHelper.UPCOMING_ALARM_TAG, alarmId)

        if (intent.action != ACTION_SKIP_UPCOMING) {
            val stopIntent = Intent(context, AlarmService::class.java).apply {
                action = AlarmService.ACTION_STOP_ALARM
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            }
            context.startService(stopIntent)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_DISMISS -> alarmRepository.dismissAlarm(alarmId)
                    ACTION_SNOOZE -> {
                        val snoozeMins = preferences.settings.first().snoozeDurationMinutes
                        alarmRepository.snoozeAlarm(alarmId, snoozeMins)
                    }
                    ACTION_SKIP_UPCOMING -> alarmRepository.skipNextOccurrence(alarmId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_DISMISS = "com.hdg.clock.ACTION_ALARM_DISMISS"
        const val ACTION_SNOOZE = "com.hdg.clock.ACTION_ALARM_SNOOZE"
        const val ACTION_SKIP_UPCOMING = "com.hdg.clock.ACTION_ALARM_SKIP_UPCOMING"
    }
}
