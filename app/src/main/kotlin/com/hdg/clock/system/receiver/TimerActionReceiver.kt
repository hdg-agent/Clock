package com.hdg.clock.system.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hdg.clock.data.repository.TimerRepository
import com.hdg.clock.system.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class TimerActionReceiver : BroadcastReceiver() {

    @Inject lateinit var timerRepository: TimerRepository

    override fun onReceive(context: Context, intent: Intent) {
        val timerId = intent.getIntExtra(NotificationHelper.EXTRA_TIMER_ID, -1)
        if (timerId == -1) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_PAUSE -> timerRepository.pause(timerId)
                    ACTION_RESUME -> timerRepository.startOrResume(timerId)
                    ACTION_ADD_MINUTE -> timerRepository.addOneMinute(timerId)
                    ACTION_DISMISS -> timerRepository.reset(timerId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_PAUSE = "com.hdg.clock.ACTION_TIMER_PAUSE"
        const val ACTION_RESUME = "com.hdg.clock.ACTION_TIMER_RESUME"
        const val ACTION_ADD_MINUTE = "com.hdg.clock.ACTION_TIMER_ADD_MINUTE"
        const val ACTION_DISMISS = "com.hdg.clock.ACTION_TIMER_DISMISS"
    }
}
