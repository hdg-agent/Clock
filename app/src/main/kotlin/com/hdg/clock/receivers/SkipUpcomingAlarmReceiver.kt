package com.hdg.clock.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hdg.clock.extensions.alarmController
import com.hdg.clock.extensions.goAsync
import com.hdg.clock.extensions.hideNotification
import com.hdg.clock.helpers.ALARM_ID
import com.hdg.clock.helpers.NOTIFICATION_ID

/**
 * Receiver responsible for dismissing *UPCOMING* alarms.
 */
class SkipUpcomingAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(ALARM_ID, -1)
        if (alarmId != -1) {
            goAsync {
                context.alarmController.skipNextOccurrence(alarmId)
            }
        }

        val notificationId = intent.getIntExtra(NOTIFICATION_ID, -1)
        if (notificationId != -1) {
            context.hideNotification(notificationId)
        }
    }
}
