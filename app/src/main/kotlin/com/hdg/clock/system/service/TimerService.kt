package com.hdg.clock.system.service

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.net.toUri
import com.hdg.clock.data.local.TimerEntity
import com.hdg.clock.data.local.TimerStatus
import com.hdg.clock.data.preferences.ClockPreferences
import com.hdg.clock.data.repository.TimerRepository
import com.hdg.clock.system.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

private const val VIBRATION_ON_MS = 400L
private const val VIBRATION_OFF_MS = 400L
private const val MILLIS_PER_SECOND = 1000L

@AndroidEntryPoint
class TimerService : Service() {

    @Inject lateinit var timerRepository: TimerRepository
    @Inject lateinit var preferences: ClockPreferences
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var notificationManager: NotificationManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observeJob: Job? = null
    private var timeoutJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var isRinging = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val initialNotification = notificationHelper.buildTimerNotification(emptyList(), emptyList())
        startForeground(NotificationHelper.NOTIFICATION_TIMER_ID, initialNotification)
        startObservingTimers()
        return START_STICKY
    }

    private fun startObservingTimers() {
        if (observeJob?.isActive == true) return
        observeJob = serviceScope.launch {
            timerRepository.observeTimers().collect { timers ->
                val running = timers.filter { it.state == TimerStatus.RUNNING.name }
                val finished = timers.filter { it.state == TimerStatus.FINISHED.name }
                if (running.isEmpty() && finished.isEmpty()) {
                    stopSelf()
                    return@collect
                }
                val notification = notificationHelper.buildTimerNotification(running, finished)
                notificationManager.notify(NotificationHelper.NOTIFICATION_TIMER_ID, notification)

                if (finished.isNotEmpty() && !isRinging) {
                    startAlert(finished.first())
                } else if (finished.isEmpty() && isRinging) {
                    stopAlert()
                }
            }
        }
    }

    private fun startAlert(timer: TimerEntity) {
        isRinging = true
        val uri = timer.soundUri?.toUri()
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        if (uri != null) {
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    setDataSource(this@TimerService, uri)
                    isLooping = true
                    prepare()
                    start()
                }
            } catch (_: IOException) {
                mediaPlayer?.release()
                mediaPlayer = null
            } catch (_: IllegalStateException) {
                mediaPlayer?.release()
                mediaPlayer = null
            }
        }
        if (timer.vibrate) {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator = vib
            vib.vibrate(
                VibrationEffect.createWaveform(longArrayOf(VIBRATION_ON_MS, VIBRATION_OFF_MS), 0),
            )
        }
        timeoutJob?.cancel()
        timeoutJob = serviceScope.launch {
            val timeoutSecs = preferences.settings.first().timerTimeoutSeconds
            delay(timeoutSecs * MILLIS_PER_SECOND)
            timerRepository.dismissAllFinished()
        }
    }

    private fun stopAlert() {
        isRinging = false
        timeoutJob?.cancel()
        timeoutJob = null
        try {
            mediaPlayer?.stop()
        } catch (_: IllegalStateException) {
            // Player was not in started state.
        }
        mediaPlayer?.release()
        mediaPlayer = null
        vibrator?.cancel()
        vibrator = null
    }

    override fun onDestroy() {
        observeJob?.cancel()
        stopAlert()
        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(NotificationHelper.NOTIFICATION_TIMER_ID)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.hdg.clock.ACTION_TIMER_START"
        const val ACTION_STOP = "com.hdg.clock.ACTION_TIMER_STOP"
    }
}
