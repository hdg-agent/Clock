package com.hdg.clock.services

import android.app.IntentService
import android.content.Intent
import com.hdg.clock.extensions.alarmController
import com.hdg.clock.extensions.config
import com.hdg.clock.helpers.ALARM_ID

class SnoozeService : IntentService("Snooze") {
    override fun onHandleIntent(intent: Intent?) {
        val id = intent!!.getIntExtra(ALARM_ID, -1)
        alarmController.snoozeAlarm(id, config.snoozeTime)
    }
}
