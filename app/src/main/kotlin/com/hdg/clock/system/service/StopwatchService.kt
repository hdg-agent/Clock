package com.hdg.clock.system.service

import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.hdg.clock.data.repository.StopwatchRepository
import com.hdg.clock.data.repository.StopwatchStatus
import com.hdg.clock.system.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val NOTIFY_THROTTLE_MS = 250L

@AndroidEntryPoint
class StopwatchService : Service() {

    @Inject lateinit var stopwatchRepository: StopwatchRepository
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var notificationManager: NotificationManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observeJob: Job? = null
    private var lastNotifyAt = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val current = stopwatchRepository.state.value
        val notification = notificationHelper.buildStopwatchNotification(
            elapsedMillis = current.elapsedMillis,
            isRunning = current.status == StopwatchStatus.RUNNING,
        )
        startForeground(NotificationHelper.NOTIFICATION_STOPWATCH_ID, notification)
        startObserving()
        return START_STICKY
    }

    private fun startObserving() {
        if (observeJob?.isActive == true) return
        observeJob = serviceScope.launch {
            stopwatchRepository.state.collect { state ->
                if (state.status == StopwatchStatus.IDLE) {
                    stopSelf()
                    return@collect
                }
                val now = System.currentTimeMillis()
                if (now - lastNotifyAt >= NOTIFY_THROTTLE_MS || state.status != StopwatchStatus.RUNNING) {
                    lastNotifyAt = now
                    val notification = notificationHelper.buildStopwatchNotification(
                        elapsedMillis = state.elapsedMillis,
                        isRunning = state.status == StopwatchStatus.RUNNING,
                    )
                    notificationManager.notify(NotificationHelper.NOTIFICATION_STOPWATCH_ID, notification)
                }
            }
        }
    }

    override fun onDestroy() {
        observeJob?.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(NotificationHelper.NOTIFICATION_STOPWATCH_ID)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.hdg.clock.ACTION_STOPWATCH_START"
        const val ACTION_STOP = "com.hdg.clock.ACTION_STOPWATCH_STOP"
    }
}
