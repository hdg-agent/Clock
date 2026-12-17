package com.hdg.clock.system.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hdg.clock.data.repository.StopwatchRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class StopwatchActionReceiver : BroadcastReceiver() {

    @Inject lateinit var stopwatchRepository: StopwatchRepository

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TOGGLE -> stopwatchRepository.startOrPause()
            ACTION_LAP -> stopwatchRepository.lap()
            ACTION_RESET -> stopwatchRepository.reset()
        }
    }

    companion object {
        const val ACTION_TOGGLE = "com.hdg.clock.ACTION_SW_TOGGLE"
        const val ACTION_LAP = "com.hdg.clock.ACTION_SW_LAP"
        const val ACTION_RESET = "com.hdg.clock.ACTION_SW_RESET"
    }
}
